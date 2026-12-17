"""Tests for the signature validator: python3 -m pytest scripts/ (CI)."""
import copy
import importlib.util
import pathlib

spec = importlib.util.spec_from_file_location("bs", pathlib.Path(__file__).with_name("build-signatures.py"))
bs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(bs)

GOOD = {"version": 1, "updated": "2026-12-17", "signatures": [{
    "id": "x-one", "category": "police", "vendor": "V", "device": "D", "radio": "wifi",
    "match": {"oui": ["00:25:DF"]}, "confidence": 0.5, "source": "https://example.org/a",
    "added": "2026-12-17", "last_verified": "2026-12-17", "status": "active"}]}


def errs(mutate):
    d = copy.deepcopy(GOOD)
    mutate(d["signatures"][0])
    return bs.validate(d)


def test_good():
    assert bs.validate(GOOD) == []


def test_needs_source():
    assert any("source" in e for e in errs(lambda s: s.pop("source")))
    assert any("https" in e for e in errs(lambda s: s.update(source="ftp://x")))


def test_rejects_random_oui():
    assert any("locally administered" in e for e in errs(lambda s: s["match"].update(oui=["82:6B:F2"])))


def test_regex_safety():
    assert any("anchored" in e for e in errs(lambda s: s.update(match={"ssid_regex": "Flock"})))
    assert any("nested" in e for e in errs(lambda s: s.update(match={"ssid_regex": "^(a+)+$"})))
    assert any("back-reference" in e for e in errs(lambda s: s.update(match={"ssid_regex": r"^(a)\1$"})))


def test_match_key_must_fit_radio():
    assert any("does not apply" in e for e in errs(lambda s: s.update(match={"company_id": 76})))


def test_duplicate_ids():
    d = copy.deepcopy(GOOD)
    d["signatures"].append(copy.deepcopy(d["signatures"][0]))
    assert any("duplicate" in e for e in bs.validate(d))


def test_repository_database_is_valid():
    import yaml
    assert bs.validate(yaml.safe_load(bs.SRC.read_text())) == []
