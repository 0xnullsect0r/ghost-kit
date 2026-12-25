"""Tests for the battery report parser: python3 -m pytest scripts/ (CI)."""
import importlib.util
import pathlib
import zipfile

HERE = pathlib.Path(__file__).parent
spec = importlib.util.spec_from_file_location("br", HERE / "battery-report.py")
br = importlib.util.module_from_spec(spec)
spec.loader.exec_module(br)

WALK = (HERE / "fixtures" / "batterystats-walk.txt").read_text()


def test_durations():
    assert br.parse_duration_ms("1h 0m 4s 211ms") == 3_604_211
    assert br.parse_duration_ms("58m 1s 980ms  (11 times)") == 3_481_980
    assert br.parse_duration_ms("0ms") == 0
    assert br.parse_duration_ms("1d 2h 0m 0s 0ms") == 26 * 3_600_000
    assert br.parse_duration_ms("402ms partial") == 402
    assert br.parse_duration_ms("nothing") is None


def test_header():
    h = br.parse(WALK)["header"]
    assert h["battery_ms"] == 3_604_211
    assert h["screen_off_ms"] == 3_281_030
    assert h["capacity_mah"] == 4558 and h["learned_capacity_mah"] == 4512
    assert h["discharge_mah"] == 162
    assert (h["discharged_lower_pct"], h["discharged_upper_pct"]) == (3, 4)
    assert h["computed_drain_mah"] == 158 and h["actual_drain_mah"] == (137, 182)


def test_app_section():
    r = br.parse(WALK)
    assert r["uid"] == "u0a245"
    assert r["power"]["total_mah"] == 31.6 and r["power"]["fgs_mah"] == 28.0
    assert r["power"]["components_mah"]["bluetooth"] == 20.1
    a = r["app"]
    assert a["ble_scan_starts"] == 11 and a["ble_scan_ms"] == 3_481_980 and a["ble_results"] == 41862
    assert a["ble_unfiltered_ms"] == 261_100
    assert a["wifi_scans"] == 9 and a["wifi_scans_bg"] == 0
    assert a["gps_ms"] == 0
    assert a["wakelock_total_ms"] == 2302
    assert [w["name"] for w in a["wakelocks"]][:2] == [
        "*job*/dev.nullsect0r.ghostkit/androidx.work.impl.background.systemjob.SystemJobService", "*alarm*"]
    assert "*launch*" not in [w["name"] for w in a["wakelocks"]]  # unused wakelocks are skipped
    assert a["wakeup_alarms"] == 6 and len(a["alarms"]) == 3
    assert a["jobs"] == [{"name": "dev.nullsect0r.ghostkit/androidx.work.impl.background.systemjob.SystemJobService",
                          "ms": 1812, "count": 1}]
    assert a["fgs_ms"] == 3_439_696 and a["cpu_ms"] == 150_173


def test_walk_passes():
    r = br.parse(WALK)
    a = br.analyse(r, "walk")
    assert abs(a["pct_per_hour"] - 3.5) < 0.01
    assert abs(a["app_pct_per_hour"] - 31.6 / 4512 * 100 / (3_604_211 / 3_600_000)) < 1e-9
    assert abs(a["app_share"] - 31.6 / 158) < 1e-9
    assert a["fails"] == [] and a["warns"] == []
    assert "Walk target" in a["notes"][0]
    out = br.render(r, a)
    assert "3.5 %/h" in out and "OK: nothing out of budget" in out


def test_levels_recorded_by_the_script_win():
    a = br.analyse(br.parse(WALK), "walk", minutes=60, start_level=90, end_level=85)
    assert a["pct_per_hour"] == 5
    assert any("Walk target" in f for f in a["fails"])


def test_problems_are_flagged():
    bad = (WALK
           .replace("Sensor GPS: 0ms realtime (0 times)", "Sensor GPS: 41m 0s 0ms realtime (120 times)")
           .replace("(total blamed realtime): 58m 1s 980ms  (11 times)", "(total blamed realtime): 58m 1s 980ms  (310 times)")
           .replace("Wifi Scan (blamed): 9s 112ms (0.3%) 9x", "Wifi Scan (blamed): 1m 41s 0ms (2.8%) 100x")
           .replace("Wake lock *alarm*: 402ms partial (6 times) max=118",
                    "Wake lock ghostkit:scan: 4m 2s 0ms partial (6 times) max=180000")
           .replace("TOTAL wake: 2s 302ms blamed partial", "TOTAL wake: 4m 4s 302ms blamed partial")
           .replace("      6 wakeup alarms", "      90 wakeup alarms"))
    a = br.analyse(br.parse(bad), "walk")
    text = " ".join(a["warns"])
    for needle in ("GPS on", "BLE scan starts/h", "Wi-Fi scans/h", "wakelocks", "held up to", "wakeup alarms/h"):
        assert needle in text, needle
    # Drive allows Wi-Fi up to the throttling ceiling (120/h) and GPS.
    d = br.analyse(br.parse(bad), "drive")
    assert not any("Wi-Fi" in w or "GPS" in w for w in d["warns"])


def test_charging_and_missing_package():
    charging = WALK.replace("currently on battery: true", "currently on battery: false").replace(
        "Time on battery: 1h 0m 4s 211ms (99.8%)", "Time on battery: 0ms (0.0%)")
    a = br.analyse(br.parse(charging), "walk")
    assert any("charging" in f for f in a["fails"])
    other = br.parse(WALK, package="org.example.other")
    assert other["uid"] is None
    assert any("isn't in this dump" in f for f in br.analyse(other, "walk")["fails"])


def test_bugreport_zip(tmp_path):
    # A bugreport: many services, a full batterystats dump with other apps' uid blocks before ours.
    full = WALK.replace("  u0a245:\n", "  u0a198:\n    Wake lock other: 9m 0s 0ms partial (3 times) max=10\n"
                                        "    Apk com.example.other:\n      (nothing executed)\n  u0a245:\n")
    text = ("== dumpstate: 2026-12-27 10:02:11\n"
            "------ DUMPSYS (dumpsys) ------\n"
            "DUMP OF SERVICE alarm:\n  Wakeup alarm *walarm*:other: 99 times\n"
            "--------- 0.010s was the duration of dumpsys alarm\n"
            "DUMP OF SERVICE batterystats:\n" + full +
            "--------- 0.300s was the duration of dumpsys batterystats\n"
            "DUMP OF SERVICE battery:\n  level: 81\n")
    z = tmp_path / "bugreport-husky-2026-12-27.zip"
    with zipfile.ZipFile(z, "w") as f:
        f.writestr("version.txt", "2.0")
        f.writestr("bugreport-husky-2026-12-27.txt", text)
    r = br.parse(br.read_input(str(z)))
    assert r["uid"] == "u0a245"
    assert r["app"]["wakelock_total_ms"] == 2302  # not the other app's
    assert r["app"]["wakeup_alarms"] == 6          # not the alarm service's list


def test_cli(tmp_path, capsys):
    f = tmp_path / "bs.txt"
    f.write_text(WALK)
    assert br.main([str(f), "--mode", "walk", "--label", "Walk, pocket"]) == 0
    assert "Walk, pocket" in capsys.readouterr().out
    assert br.main([str(f), "--json"]) == 0
    assert '"uid": "u0a245"' in capsys.readouterr().out
