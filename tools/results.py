#!/usr/bin/env python3
"""Prints a short summary of the last unit test run."""
import glob, sys, xml.etree.ElementTree as X
bad = 0
for f in sorted(glob.glob('app/build/test-results/testDebugUnitTest/*.xml')):
    r = X.parse(f).getroot(); print(r.get('name').split('.')[-1], r.get('tests'), 'tests,', r.get('failures'), 'failed,', r.get('time'), 's')
    for c in r.iter('testcase'):
        for b in c.findall('failure'):
            bad += 1; print('  ', c.get('name'), '|', ' '.join(b.text.split())[:360], [l.strip() for l in b.text.split('\n') if 'karhonglim' in l][:2])
sys.exit(bad > 0)
