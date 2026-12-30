#!/system/bin/sh
# As root: [L="de ar"] page.sh <folder>. The module's settings page in the test app on the unseen screen: every part of it in English and Persian, dark and light, as pictures. What it asks root for is checked.
O=$1; H=$(cd "$(dirname "$0")/.." && pwd); K="sh $H/tools/screen.sh"; P=dev.nextboard.test
cp $H/out/test.apk /data/local/tmp/nbtest.apk; pm install -r /data/local/tmp/nbtest.apk >/dev/null || exit 1; rm /data/local/tmp/nbtest.apk
trap '$K stop; am force-stop $P' EXIT; trap 'exit 1' TERM INT HUP
$K start </dev/null >/dev/null 2>&1; D=$(sed -n 's/^display //p' /data/local/tmp/nbt/log)
T0=$(date '+%m-%d %H:%M:%S.000')
web() { am start -f 0x10008000 --display $D -n $P/.Web "$@" >/dev/null; sleep ${W:-1.7}; }
for l in ${L:-en fa}; do for p in clips typing symbols look backup about; do web --es lang $l --es page $p $([ $l$p = enclips -o $l$p = fatyping ] && echo "--ez light true"); $K shot $O/$l-$p.png; done; done
W=2.4
web --es lang en --es page typing --es js "ctrla=[...document.querySelectorAll('#page-typing .row')].find(x=>x.innerText.includes('Ctrl+A'));ctrla.click();scrollTo(0,9999)"; $K shot $O/en-ask.png
tap() { echo "[...document.querySelectorAll('button')].find(x=>x.innerText.startsWith('$1')).click();"; }
web --es lang en --es page typing --es js "$(tap '7 days')$(tap 'Remove doubles')$(tap Deutsch)$(tap Calculator)$(tap Ctrl+A)$(tap 'Turn it on')"
web --es lang en --es page backup --es js "i=document.querySelector('#page-backup input');i.value='it\\'s \$x';$(tap 'Save to')"
# what comes of it stands below the button and above the tabs, and nothing jumps
seen() { echo "setTimeout(()=>{const e=[...document.querySelectorAll('.say')].find(x=>!x.hidden).getBoundingClientRect(),r=$2.getBoundingClientRect(),n=document.querySelector('nav').getBoundingClientRect();run('seen $1 '+(e.top>=r.bottom&&e.bottom<=n.top))},900)"; }
web --es lang en --es page about --es js "scrollTo(0,9999);$(tap 'Write a report')$(seen report report)"; sleep 0.6; $K shot $O/en-report.png
web --es lang en --es page symbols --es js "window.ksu=undefined;const w=pages.symbols.querySelector('.row');w.click();setTimeout(()=>{window.ksu={exec:()=>{}}},300)"; sleep 0.6; $K shot $O/en-lost.png
web --es lang fa --es page backup --es js "document.querySelector('#page-backup .row').click();i=document.querySelectorAll('#page-backup input')[1];i.value='wrong';document.querySelectorAll('#page-backup .main')[1].click()"; $K shot $O/fa-wrong.png
web --es lang en --es page backup --es js "r=document.querySelectorAll('#page-backup [aria-expanded]')[1];r.click();f=r.nextSibling;f.querySelector('[role=switch]').click();f.querySelector('.main').click()"
# whom Fix it asks. The key belongs to one address and goes with no other
# not echo, it would break the lines
put() { printf %s "[...document.querySelectorAll('#page-typing label')].find(x=>x.innerText.startsWith('$1')).querySelector('input,textarea').value=$2;"; }
web --es lang en --es page typing --es js "$(tap Other)$(put Address "'http://ai.example.com/v1'")$(put Model "'m 1'")$(put Key "'sk 1'")$(tap Save)$(put Address "'https://ai.example.com/v1/'")$(put Key "''")$(tap Save)$(put Key "'sk 2'")$(put 'Your wishes' "'it\\'s\\\\n\\nme'")$(tap Save)"
web --es lang en --es page typing --es js "$(tap 'AI for Fix')document.querySelector('#page-typing textarea').scrollIntoView({block:'center'});$(tap 'Remove the key')$(seen key "document.querySelector('#page-typing textarea').parentNode.nextSibling")"; sleep 0.6; $K shot $O/en-ai.png
web --es lang en --es page typing --es js "$(tap Gemini)$(put Key "'sk 3'")$(tap Save)"
web --es lang fa --es page typing --es js "document.querySelectorAll('#page-typing [aria-expanded]')[1].click();$(tap OpenRouter)document.querySelector('#page-typing textarea').scrollIntoView({block:'center'})"; $K shot $O/fa-ai.png
web --es lang en --es page typing --es js "document.querySelectorAll('#page-typing [aria-expanded]').forEach(x=>x.click());scrollTo(0,300)"; $K shot $O/en-dates.png
web --es lang en --es page typing --es js "scrollTo(0,500)"; $K shot $O/en-typing2.png
web --es lang en --es page look --es js "document.querySelector('#about').click();$(tap Channel)"
logcat -d -v raw -T "$T0" -s nbfield:I chromium:E | sed "s|sh /data/adb/modules/nextboard/settings.sh||" > $O/asked.txt; chmod 666 $O/*
asked() { grep -qF -e "$2" $O/asked.txt && echo "good $1" || { echo "BAD  $1"; grep "root:" $O/asked.txt | grep -vE " (get|files|saved)$"; }; }
asked "switches keep the rest, Ctrl+A after the warning" "set clips=100 days=7 paste=0 term=0 mic=0 ctrla=1 enter=0 left=0 shots=1 calc=0 again=1 twins=1 dates=5 code=1"
asked "tabs that were off stay off" "greek=0"
asked "a password with quotes" "save 'it'\\''s \$x'"
asked "bring one back with a password" "load '/data/media/0/Download/NextBoard backup 2026-12-28 18.30.locked' 0 'wrong'"
asked "bring one back with the settings" "load '/data/media/0/Download/NextBoard backup 2026-12-22 01.10.zip' 1"
asked "an AI of one's own, wishes with quotes and lines" "ai 'https://ai.example.com/v1' 'm 1' 'it'\\''s\\\\n\\nme' 'sk 2'"
asked "without its key" "ai 'https://api.groq.com/openai/v1' 'openai/gpt-oss-120b' 'keep my style\\nno formal words' '-'"
asked "Gemini with one tap" "ai 'https://generativelanguage.googleapis.com/v1beta/openai' 'gemini-flash-latest' 'keep my style\\nno formal words' 'sk 3'"
[ $(grep -c "root:.* ai '" $O/asked.txt) = 3 ] && echo "good no key goes to a plain or another address" || { echo "BAD  asked for more"; grep "root:.* ai '" $O/asked.txt; }
asked "what came of it is in view, below the buttons" "seen key true"
asked "a link, from the sign on top" "open 'https://t.me/NextBoard_Module'"
asked "the report's name is in view, below the button" "seen report true"
grep -qE "root: *report$" $O/asked.txt && echo "good a report" || echo "BAD  a report"
grep -qE "Uncaught|SyntaxError" $O/asked.txt && { echo "BAD  the page has errors"; grep -E "Uncaught|SyntaxError" $O/asked.txt; }; exit 0
