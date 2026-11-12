"""Run the installed production QA instrumentation once on the chosen device."""
import argparse, subprocess, time, json
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--serial',required=True)
p.add_argument('--adb',default=r'D:\Android\Sdk\platform-tools\adb.exe')
a=p.parse_args()
root=Path(__file__).resolve().parents[1]
out=root/'artifacts'/('redmi-installed-'+time.strftime('%Y%m%d-%H%M%S'))
out.mkdir(parents=True,exist_ok=True)
results=[]; bundle={}; started=time.monotonic()
args=[a.adb,'-s',a.serial,'shell','am','instrument','-w','-r','-e','allowProduction','true','mx.serviciosdigitalesmx.fixi.productionqa.test/androidx.test.runner.AndroidJUnitRunner']
proc=subprocess.Popen(args,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,encoding='utf-8',errors='replace')
report={'device':a.serial,'target':'production QA tenants','status':'running','results':results}
def save():
    report['elapsedSeconds']=round(time.monotonic()-started,1)
    (out/'results.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
save()
try:
    with (out/'instrumentation.log').open('w',encoding='utf-8') as log:
        for line in proc.stdout:
            log.write(line); log.flush()
            if line.startswith('INSTRUMENTATION_STATUS: '):
                key,_,value=line[len('INSTRUMENTATION_STATUS: '):].strip().partition('=')
                bundle[key]=value
            if line.startswith('INSTRUMENTATION_STATUS_CODE: '):
                code=int(line.split(':',1)[1])
                if code in (0,-1,-2,-3,-4) and bundle.get('test'):
                    result={'class':bundle.get('class'),'test':bundle['test'],'status':'passed' if code==0 else 'skipped' if code in (-3,-4) else 'failed'}
                    results.append(result);print(json.dumps(result),flush=True);save()
                bundle={}
    proc.wait(timeout=30)
    report['status']='passed' if proc.returncode==0 and len(results)==11 and all(r['status']=='passed' for r in results) else 'failed_or_incomplete'
finally:
    save();print('Report:',out/'results.json',flush=True)
raise SystemExit(0 if report['status']=='passed' else 1)
