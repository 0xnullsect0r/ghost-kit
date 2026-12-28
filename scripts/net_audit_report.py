#!/usr/bin/env python3
"""Report for scripts/net-audit.sh: which hosts a running Ghost Kit contacted, against scripts/network-allowlist.txt.

  python3 scripts/net_audit_report.py --uid 10123 --sockets sockets.txt [--pcap traffic.pcap]

--sockets: repeated dumps of /proc/net/{tcp,tcp6,udp,udp6} from the device (the script polls them); every remote
address owned by the app's uid is the app's traffic. --pcap: the emulator's -tcpdump capture; DNS answers and TLS
SNI / HTTP Host headers in it name those addresses, and every other name in it is reported as system traffic.
Exit 1 if the app reached a host that isn't an allowed "fetch" host or an address no name could be found for, or if
the capture names any host that is neither an allowed fetch host nor known "system" traffic.
"""
import argparse
import fnmatch
import ipaddress
import json
import socket
import struct
import sys
import urllib.request
from pathlib import Path

ALLOW = Path(__file__).resolve().parent / "network-allowlist.txt"


def load_allow():
    allow = {}
    for raw in ALLOW.read_text().splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            k, v = line.split(None, 2)[:2]
            allow.setdefault(k, []).append(v)
    return allow


def hexaddr(h):
    """/proc/net address (little-endian words) -> ip string."""
    b = bytes.fromhex(h)
    if len(b) == 4:
        return str(ipaddress.IPv4Address(b[::-1]))
    words = b"".join(b[i:i + 4][::-1] for i in range(0, 16, 4))
    ip = ipaddress.IPv6Address(words)
    return str(ip.ipv4_mapped) if ip.ipv4_mapped else str(ip)


def app_remotes(path, uid):
    out = {}
    for line in Path(path).read_text(errors="ignore").splitlines():
        f = line.split()
        if len(f) < 8 or ":" not in f[1] or f[0] == "sl":
            continue
        try:
            if int(f[7]) != uid:
                continue
            ip, port = f[2].split(":")
            ip, port = hexaddr(ip), int(port, 16)
        except ValueError:
            continue
        if port == 0 or ipaddress.ip_address(ip).is_loopback or ipaddress.ip_address(ip).is_unspecified:
            continue
        out.setdefault(ip, set()).add(port)
    return out


def dns_name(buf, off, depth=0):
    labels = []
    while off < len(buf) and depth < 20:
        n = buf[off]
        if n == 0:
            return ".".join(labels), off + 1
        if n & 0xC0 == 0xC0:
            ptr = struct.unpack(">H", buf[off:off + 2])[0] & 0x3FFF
            return ".".join(labels + [dns_name(buf, ptr, depth + 1)[0]]).strip("."), off + 2
        labels.append(buf[off + 1:off + 1 + n].decode("ascii", "replace"))
        off += 1 + n
    return ".".join(labels), off


def parse_dns(p, queried, ip_names):
    qd, an = struct.unpack(">HH", p[4:8])
    off = 12
    for _ in range(qd):
        name, off = dns_name(p, off)
        queried.add(name.lower())
        off += 4
    for _ in range(an):
        name, off = dns_name(p, off)
        typ, _cls, _ttl, ln = struct.unpack(">HHIH", p[off:off + 10])
        off += 10
        rd = p[off:off + ln]
        off += ln
        if typ == 1 and ln == 4:
            ip_names.setdefault(socket.inet_ntop(socket.AF_INET, rd), set()).add(name.lower())
        elif typ == 28 and ln == 16:
            ip_names.setdefault(socket.inet_ntop(socket.AF_INET6, rd), set()).add(name.lower())


def parse_sni(p):
    # TLS record 0x16, handshake type 1 (ClientHello); walk to the server_name extension.
    if len(p) < 43 or p[0] != 0x16 or p[5] != 1:
        return None
    off = 43
    off += 1 + p[off]
    off += 2 + struct.unpack(">H", p[off:off + 2])[0]
    off += 1 + p[off]
    end = off + 2 + struct.unpack(">H", p[off:off + 2])[0]
    off += 2
    while off + 4 <= min(end, len(p)):
        typ, ln = struct.unpack(">HH", p[off:off + 4])
        if typ == 0:
            n = struct.unpack(">H", p[off + 7:off + 9])[0]
            return p[off + 9:off + 9 + n].decode("ascii", "replace").lower()
        off += 4 + ln
    return None


def read_pcap(path):
    queried, ip_names, flows = set(), {}, {}
    data = Path(path).read_bytes()
    if len(data) < 24:
        return queried, ip_names, flows
    magic = data[:4]
    endian = "<" if magic in (b"\xd4\xc3\xb2\xa1", b"\x4d\x3c\xb2\xa1") else ">"
    link = struct.unpack(endian + "I", data[20:24])[0]
    off = 24
    while off + 16 <= len(data):
        incl = struct.unpack(endian + "I", data[off + 8:off + 12])[0]
        pkt = data[off + 16:off + 16 + incl]
        off += 16 + incl
        try:
            if link == 1:  # Ethernet
                eth = struct.unpack(">H", pkt[12:14])[0]
                ipb = pkt[14:]
            elif link == 101:  # raw IP
                ipb, eth = pkt, 0x0800 if pkt[0] >> 4 == 4 else 0x86DD
            else:
                continue
            if eth == 0x0800:
                ihl = (ipb[0] & 15) * 4
                proto, dst = ipb[9], socket.inet_ntop(socket.AF_INET, ipb[16:20])
                l4 = ipb[ihl:]
            elif eth == 0x86DD:
                proto, dst = ipb[6], socket.inet_ntop(socket.AF_INET6, ipb[24:40])
                l4 = ipb[40:]
            else:
                continue
            if proto == 17:
                sport, dport = struct.unpack(">HH", l4[:4])
                if 53 in (sport, dport):
                    parse_dns(l4[8:], queried, ip_names)
                elif dport == 123:
                    flows.setdefault(dst, set()).add("ntp")
            elif proto == 6:
                sport, dport = struct.unpack(">HH", l4[:4])
                payload = l4[(l4[12] >> 4) * 4:]
                if not payload:
                    continue
                if dport == 443:
                    sni = parse_sni(payload)
                    if sni:
                        flows.setdefault(dst, set()).add(sni)
                elif dport == 80 and payload[:4] in (b"GET ", b"POST", b"HEAD"):
                    for line in payload.split(b"\r\n"):
                        if line.lower().startswith(b"host:"):
                            flows.setdefault(dst, set()).add(line[5:].strip().decode("ascii", "replace").lower())
        except (IndexError, struct.error, ValueError):
            continue
    return queried, ip_names, flows


def m(host, pats):
    return any(fnmatch.fnmatchcase(host, p) for p in pats)


EMULATOR_DNS = {"10.0.2.3", "fec0::3"}  # the emulator's built-in resolver


def host_side_names(fetch):
    """Fallback names for addresses the capture didn't name (newer emulators leave the app's Wi-Fi traffic out of
    -tcpdump): each allowed fetch host resolved on this machine, plus GitHub's published web/api ranges when GitHub
    hosts are allowed (github.com and its release CDN rotate addresses)."""
    names, ranges = {}, []
    for host in fetch:
        if "*" in host:
            continue
        try:
            for info in socket.getaddrinfo(host, 443, proto=socket.IPPROTO_TCP):
                names.setdefault(info[4][0], set()).add(host + " (resolved here)")
        except OSError:
            pass
    if any(h == "github.com" or h.endswith(".github.com") or h.endswith(".githubusercontent.com") for h in fetch):
        try:
            with urllib.request.urlopen("https://api.github.com/meta", timeout=20) as r:
                meta = json.load(r)
            for kind in ("web", "api"):
                ranges += [(ipaddress.ip_network(c), kind) for c in meta.get(kind, [])]
        except (OSError, ValueError):
            pass
    return names, ranges


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--uid", type=int, required=True)
    ap.add_argument("--sockets", required=True)
    ap.add_argument("--pcap")
    a = ap.parse_args()
    allow = load_allow()
    fetch, system = allow.get("fetch", []), allow.get("system", [])

    remotes = app_remotes(a.sockets, a.uid)
    queried, ip_names, flows = read_pcap(a.pcap) if a.pcap and Path(a.pcap).is_file() else (set(), {}, {})
    if a.pcap and not ip_names and not flows:
        print("note: the capture has no DNS or TLS traffic (was the emulator started with -tcpdump?)")

    bad, app_hosts = [], set()
    print(f"App (uid {a.uid}) connections:")
    if not remotes:
        print("  none")
    fallback = None
    for ip, ports in sorted(remotes.items()):
        names = sorted(ip_names.get(ip, set()) | {n for n in flows.get(ip, set()) if n != "ntp"})
        if not names and ip in EMULATOR_DNS and ports == {53}:
            print(f"  ok   {ip}:53  the emulator's DNS resolver")
            continue
        if not names:
            fallback = fallback or host_side_names(fetch)
            names = sorted(fallback[0].get(ip, set()))
            addr = ipaddress.ip_address(ip)
            if not names and any(addr in net for net, _ in fallback[1]):
                kind = next(k for net, k in fallback[1] if addr in net)
                names = [("api.github.com" if kind == "api" else "github.com") + f" (GitHub's published {kind} range)"]
        if not names:
            try:
                names = [socket.gethostbyaddr(ip)[0] + " (reverse DNS)"]
            except OSError:
                names = []
        ok = any(m(n.split(" ")[0], fetch) for n in names)
        app_hosts.update(n.split(" ")[0] for n in names)
        print(f"  {'ok  ' if ok else 'FAIL'} {ip}:{','.join(map(str, sorted(ports)))}  {', '.join(names) or '(no name seen)'}")
        if not ok:
            bad.append(ip)

    names_seen = queried | {n for s in flows.values() for n in s if n != "ntp"}
    if names_seen:
        print("Every name in the device capture (DNS queries, TLS SNI, HTTP Host):")
        for n in sorted(names_seen):
            if n in app_hosts:
                label = "app"
            elif m(n, system):
                label = "system (Android itself)"
            elif m(n, fetch):
                label = "allowed fetch host (connection too short for the socket poll)"
            else:
                # On a GMS-free emulator nothing else should talk; an unknown name may be the app's traffic that the
                # half-second socket poll missed, so it fails rather than being waved through.
                label = "FAIL unknown: neither an allowed fetch host nor known system traffic"
                bad.append(n)
            print(f"  {n:45s} {label}")

    if bad:
        print("net audit: FAIL (a host that isn't an allowed fetch host or known system traffic was contacted)")
        return 1
    print("net audit: ok (every app connection went to an allowed fetch host)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
