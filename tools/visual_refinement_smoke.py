"""Synthetic QA interaction smoke; no private data or public signing."""
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

out = Path(sys.argv[1])
PACKAGE = "com.playereden.gridmates.crossroads.qa"

def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=40)

def hierarchy():
    adb("shell", "uiautomator", "dump", "/sdcard/crossroads-scene.xml")
    raw = adb("exec-out", "cat", "/sdcard/crossroads-scene.xml")
    return raw, ET.fromstring(raw)

def find(root, label):
    return [n for n in root.iter("node") if n.get("package") == PACKAGE and
            label in (n.get("text"), n.get("content-desc"))]

def dismiss_fullscreen_confirmation(root):
    # Only acknowledge the exact Android immersive education overlay observed in run 3.
    nodes=list(root.iter("node"))
    title=any(n.get("package")=="android" and n.get("resource-id")=="android:id/immersive_cling_title" and n.get("text")=="Viewing full screen" for n in nodes)
    buttons=[n for n in nodes if n.get("package")=="android" and n.get("resource-id")=="android:id/ok" and n.get("text")=="Got it" and n.get("clickable")=="true"]
    if not title or len(buttons)!=1:
        return False
    x1,y1,x2,y2=map(int,re.findall(r"\d+",buttons[0].attrib["bounds"]))
    if x2<=x1 or y2<=y1:
        raise RuntimeError("Invalid fullscreen confirmation bounds")
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
    print("Acknowledged Android fullscreen education overlay",flush=True)
    return True

def wait(label, seconds=35):
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        raw, root = hierarchy()
        if dismiss_fullscreen_confirmation(root):
            time.sleep(2)
            continue
        nodes = find(root, label)
        if nodes:
            return raw, nodes[0]
        time.sleep(1)
    (out/"failure-state.xml").write_bytes(raw)
    (out/"failure-state.png").write_bytes(adb("exec-out","screencap","-p"))
    raise RuntimeError("Expected visible UI label missing: " + label)

def tap(label):
    _, node = wait(label)
    x1,y1,x2,y2 = map(int,re.findall(r"\d+",node.attrib["bounds"]))
    if x2 <= x1 or y2 <= y1:
        raise RuntimeError("Empty bounds: " + label)
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))

def capture(name,label):
    wait(label)
    time.sleep(1)
    raw,_ = wait(label)
    png=adb("exec-out","screencap","-p")
    if len(png)<10000 or not png.startswith(bytes.fromhex("89504e470d0a1a0a")):
        raise RuntimeError("Invalid capture: " + name)
    (out/(name+".xml")).write_bytes(raw)
    (out/(name+".png")).write_bytes(png)
    results.append({"scene":name,"expected_visible_label":label})
    (out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")

def recover_launcher_anr():
    # Run 5 captured a Pixel Launcher ANR, not a Crossroads ANR.
    # Recover only before the first interaction, never during a saved race.
    for attempt in range(2):
        raw,root=hierarchy()
        nodes=list(root.iter("node"))
        title=any(n.get("package")=="android" and n.get("text")=="Pixel Launcher isn't responding" for n in nodes)
        if not title:
            return
        buttons=[n for n in nodes if n.get("package")=="android" and n.get("text")=="Close app" and n.get("clickable")=="true"]
        (out/f"startup-launcher-anr-{attempt}.xml").write_bytes(raw)
        (out/f"startup-launcher-anr-{attempt}.png").write_bytes(adb("exec-out","screencap","-p"))
        if len(buttons)!=1:
            raise RuntimeError("Launcher ANR detected but close control ambiguous")
        x1,y1,x2,y2=map(int,re.findall(r"\d+",buttons[0].attrib["bounds"]))
        if x2<=x1 or y2<=y1:
            raise RuntimeError("Invalid launcher ANR button bounds")
        adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
        time.sleep(4)
        adb("shell","am","start","-W","-n",PACKAGE+"/com.playereden.gridmates.crossroads.MainActivity")
        time.sleep(8)
        print("Recovered exact Pixel Launcher ANR before gameplay",flush=True)
    raw,root=hierarchy()
    if any(n.get("package")=="android" and n.get("text")=="Pixel Launcher isn't responding" for n in root.iter("node")):
        raise RuntimeError("Repeated Pixel Launcher ANR; emulator unstable")

results=[]
recover_launcher_anr()
capture("01-home","START RACE")
tap("Brookside Dash, Quick")
# Selection confirmed by the persistent summary or course description containing Brookside.
deadline=time.monotonic()+25
while time.monotonic()<deadline:
    raw,root=hierarchy()
    if any("Brookside" in (n.get("text") or "") for n in root.iter("node")):
        break
    time.sleep(1)
else:
    raise RuntimeError("Quick course summary did not update")
capture("02-quick-selected","START RACE")
tap("START RACE")
time.sleep(3)
raw,root=hierarchy()
(out/"03-after-start.xml").write_bytes(raw)
(out/"03-after-start.png").write_bytes(adb("exec-out","screencap","-p"))
# The map button may expose its visible text rather than merged description.
# Match either exact label, retaining actual post-start evidence on failure.
if dismiss_fullscreen_confirmation(root):
    time.sleep(2)
    raw,root=hierarchy()
map_label = "Map" if find(root,"Map") and not find(root,"Full map") else "Full map"
capture("03-active-race",map_label)
tap(map_label)
# Map dialog labels are captured for inspection; do not claim full-map semantics yet.
time.sleep(2)
raw,root=hierarchy()
if not any(n.get("package")==PACKAGE for n in root.iter("node")):
    raise RuntimeError("Crossroads not visible after map tap")
(out/"04-map-attempt.xml").write_bytes(raw)
(out/"04-map-attempt.png").write_bytes(adb("exec-out","screencap","-p"))
results.append({"scene":"04-map-attempt","status":"tap executed; visual and hierarchy review required"})
(out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")

# Run 4 captured exact map and board labels. Require map dialog, not just package.
capture("04-full-map","FULL MAP")
tap("BACK TO THE TRAIL")
capture("05-returned-board","ROLL THE DIE")
# The in-game camera lesson is distinct from Android's immersive overlay.
raw,root=hierarchy()
if find(root,"Explore the board") and find(root,"Got it"):
    tap("Got it")
capture("06-before-roll","ROLL THE DIE")
raw,root=hierarchy()
if not find(root,"Ready for your first move"):
    raise RuntimeError("Expected fresh race before first roll")
tap("ROLL THE DIE")
deadline=time.monotonic()+75
while time.monotonic()<deadline:
    raw,root=hierarchy()
    if not find(root,"Ready for your first move") and any(n.get("package")==PACKAGE for n in root.iter("node")):
        # Evidence of changed UI only; motion, legality and persistence reviewed separately.
        time.sleep(3)
        raw,root=hierarchy()
        if not find(root,"Ready for your first move"):
            (out/"07-after-roll.xml").write_bytes(raw)
            (out/"07-after-roll.png").write_bytes(adb("exec-out","screencap","-p"))
            results.append({"scene":"07-after-roll","status":"initial ready label changed; inspect actual turn state"})
            (out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")
            break
    time.sleep(1)
else:
    (out/"failure-state.xml").write_bytes(raw)
    (out/"failure-state.png").write_bytes(adb("exec-out","screencap","-p"))
    raise RuntimeError("First roll did not change initial ready state")

# Run 7 reached a legal pending route decision, not a failed race.
# Preserve whichever stable human decision the dice actually produced.
def stable_state(allow_finished=False):
    deadline=time.monotonic()+90
    while time.monotonic()<deadline:
        raw,root=hierarchy()
        if allow_finished and find(root,"JOURNEY COMPLETE") and find(root,"RACE AGAIN"):
            return None, None
        rounds=[n.get("text") for n in root.iter("node") if n.get("package")==PACKAGE and re.fullmatch(r"Round \d+ · Your turn",n.get("text") or "")]
        actions=[label for label in ("ROLL THE DIE","COMPARE OR CHOOSE PATHS") if find(root,label)]
        if len(set(rounds))==1 and len(actions)==1:
            return rounds[0],actions[0]
        time.sleep(2)
    (out/"failure-state.xml").write_bytes(raw)
    (out/"failure-state.png").write_bytes(adb("exec-out","screencap","-p"))
    raise RuntimeError("No stable human decision found")

round_label,action=stable_state()
capture("08-stable-human-turn",round_label)
capture("09-pre-restart",action)
adb("shell","am","force-stop",PACKAGE)
time.sleep(2)
adb("shell","am","start","-W","-n",PACKAGE+"/com.playereden.gridmates.crossroads.MainActivity")
time.sleep(5)
raw,root=hierarchy()
(out/"10-relaunch.xml").write_bytes(raw)
(out/"10-relaunch.png").write_bytes(adb("exec-out","screencap","-p"))
for label in ("CONTINUE RACE","Continue race","Resume race","RESUME RACE","CONTINUE"):
    if find(root,label):
        tap(label)
        break
capture("11-resumed-round",round_label)
capture("12-resumed-action",action)
if stable_state()!=(round_label,action):
    raise RuntimeError("Resumed decision differs from saved decision")
# Exercise route discovery over a bounded number of ordinary dice turns.
# No forced rolls, runtime fixtures, or arbitrary coordinate taps.
for turn in range(8):
    round_label,action=stable_state()
    if action=="COMPARE OR CHOOSE PATHS":
        capture("13-pending-route",action)
        tap(action)
        deadline=time.monotonic()+35
        while time.monotonic()<deadline:
            raw,root=hierarchy()
            counts=[n.get("text") for n in root.iter("node") if n.get("package")==PACKAGE and re.fullmatch(r"[23] paths · [1-6] steps? left",n.get("text") or "")]
            if len(counts)==1 and find(root,"Back to board"):
                capture("14-route-comparison",counts[0])
                results.append({"scene":"14-route-comparison","status":"legal route count and remaining steps visible","summary":counts[0]})
                (out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")
                break
            time.sleep(1)
        else:
            (out/"failure-state.xml").write_bytes(raw)
            (out/"failure-state.png").write_bytes(adb("exec-out","screencap","-p"))
            raise RuntimeError("Route comparison not confirmed")
        break
    tap(action)
    # Wait for initial animation to clear before locating the next stable action.
    time.sleep(8)
else:
    results.append({"scene":"route-comparison","status":"not encountered within eight additional rolls; not verified"})
    (out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")
    raise RuntimeError("Route coverage not achieved in bounded gameplay sequence")

# Select a genuinely enabled route card using its text and clickable ancestor.
# Prefer the observed low-risk Brook Walk when available, otherwise the
# first card in the route sheet with an explicit risk label.
raw,root=hierarchy()
parents={child:parent for parent in root.iter("node") for child in parent}
cards=[]
for node in root.iter("node"):
    if node.get("package")!=PACKAGE or node.get("text") not in ("Low risk","Medium risk","Moderate risk","High risk"):
        continue
    card=parents.get(node)
    while card is not None and card.get("clickable")!="true":
        card=parents.get(card)
    if card is None or card.get("enabled")!="true" or card in cards:
        continue
    if any(re.search(r"spaces? to Finish",n.get("text") or "") for n in card.iter("node")):
        cards.append(card)
if len(cards) not in (2,3):
    raise RuntimeError("Could not identify all enabled route cards")
chosen=next((card for card in cards if any(n.get("text")=="Brook Walk" for n in card.iter("node"))),cards[0])
labels=[n.get("text") for n in chosen.iter("node") if n.get("text")]
if not labels:
    raise RuntimeError("Route card has no text")
x1,y1,x2,y2=map(int,re.findall(r"\d+",chosen.attrib["bounds"]))
if x2<=x1 or y2<=y1:
    raise RuntimeError("Route card has empty bounds")
results.append({"scene":"route-selection","selected_card":labels})
(out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")
adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
time.sleep(5)
raw,root=hierarchy()
(out/"15-after-route.xml").write_bytes(raw)
(out/"15-after-route.png").write_bytes(adb("exec-out","screencap","-p"))
# The next stable player decision must be reachable, and the exact old
# comparison summary must no longer be present. Do not claim route legality
# or movement correctness solely from dismissal.
next_round,next_action=stable_state(allow_finished=True)
raw,root=hierarchy()
if find(root,counts[0]):
    raise RuntimeError("Original route comparison still visible")
if next_round is None:
    capture("16-post-route-finished","JOURNEY COMPLETE")
    results.append({"scene":"route-continuation","status":"race completed before next human decision"})
else:
    capture("16-post-route-turn",next_round)
    capture("17-post-route-action",next_action)
    results.append({"scene":"route-continuation","round":next_round,"action":next_action,"status":"subsequent stable human decision reached"})
(out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")

# End-to-end completion: use only enabled visible actions, bounded by time and count.
def choose_visible_route(root):
    parents={child:parent for parent in root.iter("node") for child in parent}
    cards=[]
    for node in root.iter("node"):
        if node.get("package")!=PACKAGE or node.get("text") not in ("Low risk","Medium risk","Moderate risk","High risk"):
            continue
        card=parents.get(node)
        while card is not None and card.get("clickable")!="true":
            card=parents.get(card)
        if card is not None and card.get("enabled")=="true" and card not in cards and any(re.search(r"spaces? to Finish",n.get("text") or "") for n in card.iter("node")):
            cards.append(card)
    if not cards:
        return False
    card=next((c for c in cards if any(n.get("text")=="Low risk" for n in c.iter("node"))),cards[0])
    x1,y1,x2,y2=map(int,re.findall(r"\d+",card.attrib["bounds"]))
    if x2<=x1 or y2<=y1:
        raise RuntimeError("Empty route card bounds")
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
    return True

deadline=time.monotonic()+600
actions=0
while time.monotonic()<deadline and actions<48:
    raw,root=hierarchy()
    if find(root,"JOURNEY COMPLETE") and find(root,"RACE AGAIN"):
        break
    if find(root,"SEE RACE RESULTS"):
        tap("SEE RACE RESULTS")
    elif choose_visible_route(root):
        pass
    elif any(n.get("enabled")=="true" for n in find(root,"COMPARE OR CHOOSE PATHS")):
        tap("COMPARE OR CHOOSE PATHS")
    elif any(n.get("enabled")=="true" for n in find(root,"ROLL THE DIE")):
        tap("ROLL THE DIE")
    else:
        time.sleep(2)
        continue
    actions+=1
    time.sleep(7)
else:
    (out/"failure-state.xml").write_bytes(raw)
    (out/"failure-state.png").write_bytes(adb("exec-out","screencap","-p"))
    raise RuntimeError("Race completion not reached within bounded natural play")
capture("18-journey-complete","JOURNEY COMPLETE")
capture("19-results-rematch-control","RACE AGAIN")
tap("RACE AGAIN")
capture("20-rematch-round-one","Round 1 · Your turn")
capture("21-rematch-ready","Ready for your first move")
capture("22-rematch-roll","ROLL THE DIE")
results.append({"scene":"completion-rematch","actions":actions,"status":"results displayed and fresh human turn verified; lifetime stats not independently checked"})
(out/"interaction-receipt.json").write_text(json.dumps(results,indent=2)+"\n")
