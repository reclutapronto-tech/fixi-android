"""Run all existing instrumented E2E scenarios sequentially on one physical device.

Requires an isolated RepairShop API on localhost:8080. Uses adb reverse and the
separate .integration package; never clears or uninstalls the normal application.
"""
import argparse, json, os, subprocess, sys, time, urllib.request
from pathlib import Path
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--serial', required=True)
p.add_argument('--production-qa', action='store_true', help='Explicitly authorized production API run in a separate QA app; each scenario creates its own QA tenant.')
p.add_argument('--adb', default=str(Path(os.environ.get('ANDROID_HOME',r'D:\Android\Sdk'))/'platform-tools'/'adb.exe'))
a=p.parse_args()
out=root/'artifacts'/('redmi-full-'+time.strftime('%Y%m%d-%H%M%S'))
out.mkdir(parents=True,exist_ok=True)
result={'status':'blocked','device':a.serial,'results':[], 'scope':'all existing Android instrumented scenarios; not proof of every possible product behavior'}
def command(args,timeout=30):
    return subprocess.check_output(args,cwd=root,stderr=subprocess.STDOUT,timeout=timeout,text=True)
mapping_created=False
exit_code=2
try:
    command([a.adb,'-s',a.serial,'get-state'])
    result['android']=command([a.adb,'-s',a.serial,'shell','getprop','ro.build.version.release']).strip()
    try:
        if a.production_qa: raise StopIteration()
        with urllib.request.urlopen('http://127.0.0.1:8080/readyz',timeout=5) as response:
            if response.status!=200: raise RuntimeError('API is not ready')
    except StopIteration:
        pass
    except Exception:
        raise RuntimeError('Isolated RepairShop API unavailable at localhost:8080; full suite was not started. Production cannot use the integration suite unchanged: it includes financial records and deletion scenarios.')
    if not a.production_qa:
        existing=command([a.adb,'-s',a.serial,'reverse','--list'])
        if 'tcp:8080' in existing:
            raise RuntimeError('An adb reverse mapping already uses port 8080; preserved.')
        command([a.adb,'-s',a.serial,'reverse','tcp:8080','tcp:8080'])
        mapping_created=True
    env=dict(os.environ,ANDROID_SERIAL=a.serial,FIXI4V_INTEGRATION_API_BASE_URL='http://127.0.0.1:8080/api/v1/')
    execution_started=time.time()
    with (out/'gradle.log').open('w',encoding='utf-8') as log:
        args=[str(root/'gradlew.bat'),'--no-daemon']
        if a.production_qa:
            args += ['-PFIXI_PRODUCTION_QA=true','-Pandroid.testInstrumentationRunnerArguments.allowProduction=true',':app:testDebugUnitTest',':app:connectedProductionQaAndroidTest']
        else: args += [':app:connectedIntegrationAndroidTest']
        task=subprocess.run(args,cwd=root,env=env,stdout=log,stderr=subprocess.STDOUT,timeout=3600)
    variant='productionQa' if a.production_qa else 'integration'
    files=list((root/('app/build/outputs/androidTest-results/connected/'+variant)).glob('TEST-*.xml'))
    result['buildExitCode']=task.returncode
    for file in files:
        if file.stat().st_mtime < execution_started: continue
        for case in ET.parse(file).iter('testcase'):
            result['results'].append({'class':case.get('classname'),'name':case.get('name'),'seconds':case.get('time'),'status':'failed' if case.find('failure') is not None or case.find('error') is not None else 'skipped' if case.find('skipped') is not None else 'passed'})
    ok=task.returncode==0 and len(result['results'])>=11 and all(r['status']=='passed' for r in result['results'])
    result['status']='passed' if ok else 'failed_or_incomplete'
    exit_code=0 if ok else 1
except Exception as error:
    result['reason']=str(error)
finally:
    if mapping_created:command([a.adb,'-s',a.serial,'reverse','--remove','tcp:8080'])
    (out/'results.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps(result,ensure_ascii=False,indent=2))
    print('Report:',out/'results.json')
sys.exit(exit_code)
