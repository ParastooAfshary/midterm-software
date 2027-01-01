"""Render independent success and alternative paths as DOT and PlantUML and SVG."""
from pathlib import Path
import json
import subprocess
from alternative_paths import PATHS, EMPTY

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs/diagrams/paths"
OUT.mkdir(parents=True, exist_ok=True)

def generate(story, number, label, checks, result, selected=None):
    name = f"path-{story:02}-{number:02}"
    q = lambda value: json.dumps(value, ensure_ascii=False)
    dot = ['digraph path {', 'graph [bgcolor="white" ranksep="0.35"];',
           'node [shape=box fontname="DejaVu Sans" fontsize=12 style="rounded"];',
           'edge [fontname="DejaVu Sans" fontsize=11];',
           'start [shape=circle label="" width=0.2];',
           'end [shape=doublecircle label="" width=0.2];']
    plant = ["@startuml", f"title US {story} path {number} {label}", "start"]
    previous = "start"
    for j,(action, predicate, failure) in enumerate(checks):
        dot += [f'a{j} [label={q(action)}];', f'{previous} -> a{j};',
                f'd{j} [shape=diamond label={q(predicate)}];', f'a{j} -> d{j};']
        plant += [f":{action};"]
        chosen = selected is not None and j == selected
        branch = "no" if chosen else "yes"
        plant += [f"if ({predicate}) then (yes)"] if not chosen else [
            f"if ({predicate}) then (yes)", "stop", "else (no)"]
        if chosen:
            dot += [f'f [label={q(failure)}];', f'd{j} -> f [label="No"];', 'f -> end;']
            plant += [f":{failure};", ":Return without changing data;", "stop", "endif"]
            break
        previous = f"d{j}"
        # Keep only the selected route in this individual diagram.
        dot.append(f'// outgoing Yes from d{j} continues to the next action')
    else:
        if checks:
            previous = f"d{len(checks)-1}"
        for j, action in enumerate(result):
            dot += [f'r{j} [label={q(action)}];', f'{previous} -> r{j}' +
                    (' [label="Yes"]' if previous.startswith("d") else '') + ';']
            plant += [f":{action};"]
            previous = f"r{j}"
        dot += [f'{previous} -> end;']
    # Label the intermediate chosen success edges explicitly.
    dot = [line.replace(' -> a', ' -> a') for line in dot]
    for j in range(1,len(checks)):
        dot = [line.replace(f'd{j-1} -> a{j};', f'd{j-1} -> a{j} [label="Yes"];') for line in dot]
    # Balance the nested decisions in PlantUML.
    if selected is None:
        for _,_,failure in reversed(checks):
            plant += ["else (no)", f":{failure};", "stop", "endif"]
    else:
        for _,_,failure in reversed(checks[:selected]):
            plant += ["else (no)", f":{failure};", "stop", "endif"]
    # PlantUML uses detached exits for routes drawn in other files.
    plant = ["@startuml", f"title US {story} path {number} {label}", "start"]
    opened = 0
    for j,(action, predicate, failure) in enumerate(checks):
        plant += [f":{action};"]
        if selected is not None and j == selected:
            plant += [f"if ({predicate}) then (yes)", "detach", "else (no)",
                      f":{failure};", "stop", "endif"]
            break
        plant += [f"if ({predicate}) then (yes)"]
        opened += 1
    else:
        plant += [f":{action};" for action in result]
    for _ in range(opened):
        plant += ["else (no)", "detach", "endif"]
    plant += ["stop", "@enduml"]
    dot += ["}"]
    (OUT/(name+".dot")).write_text("\n".join(dot)+"\n",encoding="utf8")
    (OUT/(name+".puml")).write_text("\n".join(plant)+"\n",encoding="utf8")
    subprocess.run(["dot","-Tsvg",str(OUT/(name+".dot")),"-o",str(OUT/(name+".svg"))],check=True)

for i,(title,checks,success) in enumerate(PATHS,1):
    generate(i,0,"Success",checks,success)
    for j,(_,_,failure) in enumerate(checks):
        generate(i,j+1,failure,checks[:j+1],[],selected=j)
    for k,(action,predicate,failure,result) in enumerate(EMPTY.get(i,[]),len(checks)+1):
        # Read-only alternatives include the successful authorization prefix.
        extended = checks + [(action,predicate,failure)]
        generate(i,k,failure,extended,[],selected=len(extended)-1)
