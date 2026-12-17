"""Native XML/contract geometry checks, not a SceneGraph renderer."""
from pathlib import Path
import xml.etree.ElementTree as E

roku = Path(__file__).resolve().parents[1] / "roku"
screens = roku / "components" / "screens"
# Fail before packaging if the two release version declarations diverge.
manifest = dict(line.split("=", 1) for line in (roku / "manifest").read_text().splitlines() if "=" in line)
versions = dict(line.split("=", 1) for line in (roku.parent / "release/versions.properties").read_text().splitlines() if "=" in line)
assert ".".join(manifest[k + "_version"] for k in ("major", "minor", "build")) == versions["roku.version"], "Roku version mismatch"

def node(file, name):
    return E.parse(screens / file).getroot().find(f".//*[@id='{name}']")

def xy(el):
    return [int(v.strip()) for v in el.attrib["translation"][1:-1].split(",")]

def box(file, name):
    el = node(file, name)
    x, y = xy(el)
    return x, y, x+int(el.attrib["width"]), y+int(el.attrib["height"])

home = "HomeScreen.xml"
title = "DirectTitleScreen.xml"
hx, hy = xy(node(home, "heroAction"))
rx, ry = xy(node(home, "rows"))
assert box(home, "heroTitle")[3] < box(home, "heroInfo")[1]
assert box(home, "heroDesc")[3] < hy and hy+63 < ry
# The initial Home deliberately peeks into the next shelf rather than forcing a full row.
assert rx == 104 and ry == 678
assert ry + 348 <= 1026
assert box(home, "browseProgressFill")[3] <= 51
assert int(node(home, "browseProgressText").get("height")) <= 38
assert box(home, "browseTitle")[2] <= 1016 and box(home, "browseTitle")[3] <= 717
assert box(home, "browseInfo")[1] >= 717 and box(home, "browseDesc")[3] < box(home, "browseNext")[1]
assert box(home, "browseShelf")[2] < box(home, "browseNeighborLabel")[0]
assert box(home, "browseNeighborLabel")[2] < box(home, "browseCount")[0]
preview = "CinemaGlassPreview.xml"
assert 205 + box(preview, "posterKind")[3] < box(home, "browseCommandPanel")[1]
assert box(home, "browseCommandPanel")[3] < box(home, "browseNext")[1]
assert box(home, "browseCommandHeading")[3] < box(home, "browseActionHint")[1]
assert box(home, "browseActionHint")[3] < box(home, "browseContext")[1]
nav = E.parse(roku / "components/widgets/CinemaGlassNav.xml").getroot()
nav_right = 0
for i in range(6):
    label = nav.find(f".//*[@id='navLabel{i}']")
    group = next(g for g in nav.findall(".//Group") if label in list(g))
    x, _ = xy(group)
    assert int(label.get("width")) >= 150
    assert x >= nav_right
    nav_right = x + int(label.get("width"))
assert xy(node(home, "primaryNav"))[0] + nav_right < box(home, "account")[0]
settings = "SettingsScreen.xml"
assert xy(node(settings, "categories"))[0] + 408 < xy(node(settings, "list"))[0]
assert node("IptvScreen.xml", "catalogueDeadline").get("repeat") == "false"
for index in range(3):
    x, y = xy(node(home, f"glassNeighbor{index}"))
    assert x >= 1016 and x + 236 <= 1824 and y == 205
for index in range(7):
    x, y = xy(node(home, f"glassPeek{index}"))
    assert x >= 96 and x + 236 <= 1824 and y == 922
    assert node(home, f"glassPeek{index}").get("compact") == "true"
    assert y + 102 <= 1026
card = node("SessionCard.xml", "image")
assert int(card.get("height")) / int(card.get("width")) >= 1.45
assert "session_veil" not in (screens / home).read_text()
assert "session_base" not in (screens / home).read_text()
assert node(title, "episodes").get("itemComponentName") == "TitleEpisodeItem"
# Backdrop is behind the copy and a full-width gradient, not a foreground card.
assert box(title, "sessionBackdrop")[0] >= 700 and box(title, "sessionBackdrop")[2] <= 1824
assert box(title, "poster")[0] > box(title, "title")[2]
assert box(title, "title")[3] < box(title, "description")[1]
assert box(title, "description")[3] < box(title, "status")[1]
assert box(title, "status")[3] < xy(node(title, "episodes"))[1]
assert box(title, "poster")[3] < xy(node(title, "titleContext"))[1]
assert xy(node(title, "titleContext"))[0] > box(title, "description")[2]
assert xy(node(title, "titleContext"))[1] + 184 < box(title, "footer")[1]
assert box("PlayerScreen.xml", "osdMode")[2] < box("PlayerScreen.xml", "osdTracks")[0]
assert box("PlayerScreen.xml", "osdTracks")[2] < box("PlayerScreen.xml", "osdState")[0]
assert xy(node(title, "seasons"))[1] + 55 < xy(node(title, "episodes"))[1]
assert xy(node(title, "episodes"))[1] + 4*55 + 3*7 < box(title, "footer")[1]
assert node("IptvScreen.xml", "directoryDeadline").get("repeat") == "false"
# Validate the resources and matching focus-text contrast across every migrated surface.
glass_screens = (home, title, "DetailsScreen.xml", "SearchScreen.xml", "LibraryScreen.xml",
                 "IptvScreen.xml", "SettingsScreen.xml", "PlayerScreen.xml")
for file in glass_screens:
    root = E.parse(screens / file).getroot()
    assert any(el.get("uri") == "pkg:/images/home_glass_panel.9.png" for el in root.iter()), file
for path in (roku / "components").rglob("*.xml"):
    for el in E.parse(path).getroot().iter():
        for key in ("uri", "focusBitmapUri", "focusFootprintBitmapUri"):
            uri = el.get(key, "")
            if uri.startswith("pkg:/images/home_glass_"):
                assert (roku / uri[5:]).exists(), (path, uri)
        if el.get("focusBitmapUri") == "pkg:/images/home_glass_focus.9.png":
            for color in ("focusedColor", "focusedTextColor"):
                if color in el.attrib:
                    assert el.get(color) == "0xFFFFFFFF", (path, color)
assert node("PlayerScreen.xml", "statusPlate").tag == "Poster"
for i in range(7):
    assert node("PlayerScreen.xml", f"browsePlate{i}").tag == "Rectangle"
for r in range(7):
    for c in range(6):
        assert node("PlayerScreen.xml", f"guidePlate{r}_{c}").tag == "Rectangle"
    assert xy(node("PlayerScreen.xml", f"browseRow{r}"))[1] + 80 < 790
assert box("PlayerScreen.xml", "browseNext")[3] < 968
assert node("PlayerScreen.xml", "guideDelay").get("repeat") == "false"
home_code = (screens / "HomeScreen.brs").read_text()
title_code = (screens / "DirectTitleScreen.brs").read_text()
assert "current.id <> m.heroItem.id or current.type <> m.heroItem.type" in home_code
assert 'm.railLayer.visible = true' in home_code
assert 'if key = "right" or key = "back"' in home_code
assert 'm.heroAction.buttonSelected = 0' in home_code and 'actions.Push("Ver ficha")' in home_code
assert 'kind: "directepisodes"' in title_code and 'kind: "directvod"' not in title_code
assert title_code.count("directTitleCurrent(m.pick)") >= 7
print("PASS native episode/shelf geometry, resource paths, and exact title dispatch contract")
