// ghostsensor — receive-only Wi-Fi/BLE observation forwarder for Ghost Kit (and ghostmap).
//
// Prints one JSON object per line on USB serial, and streams the same lines to the Ghost Kit app over a BLE GATT
// link (docs/spec/esp32-link.md), e.g.
//   {"radio":"wifi","frame":"probe","mac":"b4:1e:52:..","ssid":null,
//    "ie":"2,12,127,221:506f9a16030103,...","rssi":-71,"chan":6}
//   {"radio":"ble","frame":"adv","mac":"..","name":"..","service_uuids":[..],
//    "company_ids":[..],"mfg_data":[".."],"service_data":[".."],"rssi":-80}
// Signature matching happens on the host (the Ghost Kit app, or `ghostmap scan --backend serial`), so signatures
// live in one place and the firmware never needs updating for them.
//
// Receive-only towards everything else: Wi-Fi is in promiscuous mode and BLE scanning is passive. Nothing is sent to
// other devices (no probes, no scan requests, no deauth, no connects). The only transmission is the sensor's own BLE
// advertisement and link, so the owner's phone can connect to it (build flag GK_BLE_LINK, on by default).

#include <Arduino.h>
#include <NimBLEDevice.h>
#include <esp_wifi.h>

static const uint8_t CHANNELS[] = {1, 6, 11, 2, 7, 12, 3, 8, 13, 4, 9, 5, 10};
static const uint32_t HOP_MS = 220;          // Flock probes every ~125 ms; 220 ms dwell catches them
static const uint32_t DEDUP_MS = 5000;       // same mac+frame suppressed for 5 s

// ---------------------------------------------------------------- output queue
// Promiscuous callback runs in the Wi-Fi task: keep it short, hand lines over.
static QueueHandle_t lineQ;
struct Line { char s[480]; };

// ---------------------------------------------------------------- BLE link to the phone (docs/spec/esp32-link.md)
#ifndef GK_BLE_LINK
#define GK_BLE_LINK 1
#endif
static const char *GK_SERVICE = "8a16b63c-a42c-4d60-9122-dcee056d2233";
static const char *GK_LINES   = "4e97afdf-95ec-49c2-9755-c8867bf210f2";  // notify: newline-terminated JSON lines, chunked
static NimBLECharacteristic *linesChar = nullptr;
static volatile bool phoneConnected = false;

class LinkCB : public NimBLEServerCallbacks {
  void onConnect(NimBLEServer *, NimBLEConnInfo &) override { phoneConnected = true; }
  void onDisconnect(NimBLEServer *, NimBLEConnInfo &, int) override {
    phoneConnected = false;
    NimBLEDevice::startAdvertising();
  }
};

// Sends one line to the phone in chunks of the negotiated MTU minus 3; the phone splits on '\n'.
static void sendToPhone(const char *s) {
  if (!GK_BLE_LINK || !phoneConnected || linesChar == nullptr) return;
  size_t n = strlen(s);
  uint16_t mtu = NimBLEDevice::getMTU();
  size_t chunk = mtu > 23 ? mtu - 3 : 20;
  static char buf[520];
  size_t total = n < sizeof(buf) - 1 ? n : sizeof(buf) - 2;
  memcpy(buf, s, total);
  buf[total++] = '\n';
  for (size_t o = 0; o < total; o += chunk) {
    size_t len = total - o < chunk ? total - o : chunk;
    linesChar->setValue((const uint8_t *)buf + o, len);
    linesChar->notify();
  }
}

static void emit(const char *s) {
  Line l;
  strncpy(l.s, s, sizeof(l.s) - 1);
  l.s[sizeof(l.s) - 1] = 0;
  xQueueSend(lineQ, &l, 0);   // drop if full rather than block the radio task
}

// ---------------------------------------------------------------- dedup
struct Seen { uint8_t mac[6]; uint8_t kind; uint32_t t; };
static Seen seen[64];
static uint8_t seenIdx = 0;
static portMUX_TYPE seenMux = portMUX_INITIALIZER_UNLOCKED;

static bool recentlySeen(const uint8_t *mac, uint8_t kind) {
  uint32_t now = millis();
  bool hit = false;
  portENTER_CRITICAL(&seenMux);
  for (auto &e : seen) {
    if (e.kind == kind && memcmp(e.mac, mac, 6) == 0 && now - e.t < DEDUP_MS) { hit = true; break; }
  }
  if (!hit) {
    memcpy(seen[seenIdx].mac, mac, 6);
    seen[seenIdx].kind = kind;
    seen[seenIdx].t = now;
    seenIdx = (seenIdx + 1) % 64;
  }
  portEXIT_CRITICAL(&seenMux);
  return hit;
}

// ---------------------------------------------------------------- helpers
static void macStr(const uint8_t *m, char *out) {
  sprintf(out, "%02x:%02x:%02x:%02x:%02x:%02x", m[0], m[1], m[2], m[3], m[4], m[5]);
}

// JSON-escape a short byte string (SSID / BLE name).
static void jsonStr(const uint8_t *p, int n, char *out, int cap) {
  int o = 0;
  out[o++] = '"';
  for (int i = 0; i < n && o < cap - 8; i++) {
    uint8_t c = p[i];
    if (c == '"' || c == '\\') { out[o++] = '\\'; out[o++] = c; }
    else if (c < 0x20 || c > 0x7e) { o += sprintf(out + o, "\\u%04x", c); }
    else out[o++] = c;
  }
  out[o++] = '"';
  out[o] = 0;
}

// ---------------------------------------------------------------- Wi-Fi
static void IRAM_ATTR onPromisc(void *buf, wifi_promiscuous_pkt_type_t type) {
  if (type != WIFI_PKT_MGMT) return;
  auto *pkt = (wifi_promiscuous_pkt_t *)buf;
  const uint8_t *f = pkt->payload;
  int len = pkt->rx_ctrl.sig_len - 4;          // strip FCS
  if (len < 24) return;
  uint8_t subtype = (f[0] >> 4) & 0x0f;
  int ieStart;
  const char *frame;
  if (subtype == 4) { frame = "probe"; ieStart = 24; }
  else if (subtype == 8) { frame = "beacon"; ieStart = 36; }
  else return;
  const uint8_t *mac = f + 10;
  if (recentlySeen(mac, subtype)) return;

  char ssid[100] = "null";
  char ie[200];
  int io = 0;
  ie[0] = 0;
  for (int p = ieStart; p + 2 <= len;) {
    uint8_t id = f[p], l = f[p + 1];
    if (p + 2 + l > len) break;
    const uint8_t *d = f + p + 2;
    if (id == 0) {
      if (l > 0 && strcmp(ssid, "null") == 0) jsonStr(d, l, ssid, sizeof(ssid));
    } else if (io < (int)sizeof(ie) - 24) {
      if (io) ie[io++] = ',';
      if (id == 221) {
        io += sprintf(ie + io, "221:");
        for (int k = 0; k < l && k < 8; k++) io += sprintf(ie + io, "%02x", d[k]);
      } else {
        io += sprintf(ie + io, "%u", id);
      }
    }
    p += 2 + l;
  }
  char m[18];
  macStr(mac, m);
  char line[480];
  snprintf(line, sizeof(line),
           "{\"radio\":\"wifi\",\"frame\":\"%s\",\"mac\":\"%s\",\"ssid\":%s,\"ie\":\"%s\",\"rssi\":%d,\"chan\":%d}",
           frame, m, ssid, ie, pkt->rx_ctrl.rssi, pkt->rx_ctrl.channel);
  emit(line);
}

// ---------------------------------------------------------------- BLE
static void hexOut(const uint8_t *p, size_t n, char *out, size_t cap) {
  size_t o = 0;
  for (size_t i = 0; i < n && o + 3 < cap; i++) o += sprintf(out + o, "%02x", p[i]);
  out[o] = 0;
}

class AdvCB : public NimBLEScanCallbacks {
  void onResult(const NimBLEAdvertisedDevice *d) override {
    const uint8_t *addr = d->getAddress().getVal();      // little-endian
    uint8_t mac[6];
    for (int i = 0; i < 6; i++) mac[i] = addr[5 - i];
    if (recentlySeen(mac, 0xB1)) return;
    char line[480], m[18], name[80] = "null", tmp[130];
    macStr(mac, m);
    if (d->haveName()) {
      std::string n = d->getName();
      jsonStr((const uint8_t *)n.data(), n.size(), name, sizeof(name));
    }
    int o = snprintf(line, sizeof(line), "{\"radio\":\"ble\",\"frame\":\"adv\",\"mac\":\"%s\",\"name\":%s,\"service_uuids\":[", m, name);
    for (int i = 0; i < (int)d->getServiceUUIDCount() && o < 300; i++)
      o += snprintf(line + o, sizeof(line) - o, "%s\"%s\"", i ? "," : "", d->getServiceUUID(i).toString().c_str());
    for (int i = 0; i < (int)d->getServiceDataCount() && o < 330; i++)
      o += snprintf(line + o, sizeof(line) - o, "%s\"%s\"", (i || d->getServiceUUIDCount()) ? "," : "",
                    d->getServiceDataUUID(i).toString().c_str());
    o += snprintf(line + o, sizeof(line) - o, "],\"company_ids\":[");
    std::string md = d->haveManufacturerData() ? d->getManufacturerData() : std::string();
    if (md.size() >= 2) o += snprintf(line + o, sizeof(line) - o, "%u", (uint8_t)md[0] | ((uint8_t)md[1] << 8));
    hexOut((const uint8_t *)md.data(), md.size() > 2 ? (md.size() - 2 > 48 ? 48 : md.size() - 2) : 0,
           tmp, sizeof(tmp));
    o += snprintf(line + o, sizeof(line) - o, "],\"mfg_data\":[%s%s%s],\"service_data\":[",
                  md.size() > 2 ? "\"" : "", md.size() > 2 ? tmp : "", md.size() > 2 ? "\"" : "");
    for (int i = 0; i < (int)d->getServiceDataCount() && o < 420; i++) {
      std::string sd = d->getServiceData(i);
      hexOut((const uint8_t *)sd.data(), sd.size() > 24 ? 24 : sd.size(), tmp, sizeof(tmp));
      o += snprintf(line + o, sizeof(line) - o, "%s\"%s\"", i ? "," : "", tmp);
    }
    snprintf(line + o, sizeof(line) - o, "],\"rssi\":%d}", d->getRSSI());
    emit(line);
  }
};

// ---------------------------------------------------------------- main
void setup() {
  Serial.begin(115200);
  lineQ = xQueueCreate(48, sizeof(Line));

  wifi_init_config_t cfg = WIFI_INIT_CONFIG_DEFAULT();
  esp_wifi_init(&cfg);
  esp_wifi_set_storage(WIFI_STORAGE_RAM);
  esp_wifi_set_mode(WIFI_MODE_NULL);           // no STA/AP: we never associate or transmit
  esp_wifi_start();
  wifi_promiscuous_filter_t flt = {.filter_mask = WIFI_PROMIS_FILTER_MASK_MGMT};
  esp_wifi_set_promiscuous_filter(&flt);
  esp_wifi_set_promiscuous_rx_cb(&onPromisc);
  esp_wifi_set_promiscuous(true);

  NimBLEDevice::init("ghostsensor");
#if GK_BLE_LINK
  NimBLEDevice::setMTU(247);
  NimBLEServer *server = NimBLEDevice::createServer();
  server->setCallbacks(new LinkCB());
  NimBLEService *svc = server->createService(GK_SERVICE);
  linesChar = svc->createCharacteristic(GK_LINES, NIMBLE_PROPERTY::NOTIFY);
  svc->start();
  NimBLEAdvertising *adv = NimBLEDevice::getAdvertising();
  adv->addServiceUUID(GK_SERVICE);
  adv->setName("ghostsensor");
  adv->start();
#endif
  NimBLEScan *scan = NimBLEDevice::getScan();
  scan->setScanCallbacks(new AdvCB(), true);   // true = report duplicates (we dedup ourselves)
  scan->setActiveScan(false);                  // passive: never send scan requests
  scan->setInterval(97);
  scan->setWindow(37);
  scan->setDuplicateFilter(0);
  scan->start(0, false, true);                 // duration 0 = scan forever

  Serial.println("{\"ghostsensor\":\"ready\",\"version\":2}");
}

void loop() {
  static uint32_t lastHop = 0;
  static uint8_t ch = 0;
  if (millis() - lastHop > HOP_MS) {
    ch = (ch + 1) % sizeof(CHANNELS);
    esp_wifi_set_channel(CHANNELS[ch], WIFI_SECOND_CHAN_NONE);
    lastHop = millis();
  }
  Line l;
  while (xQueueReceive(lineQ, &l, 0) == pdTRUE) {
    Serial.println(l.s);
    // The phone scans BLE itself; over the link it only needs what it can't see: Wi-Fi frames.
    if (strncmp(l.s, "{\"radio\":\"wifi\"", 16) == 0) sendToPhone(l.s);
  }
  delay(5);
}
