/**
 * k6 load test — EntityManager Bug Demo
 *
 * Install k6: https://k6.io/docs/get-started/installation/
 *
 * Usage:
 *   Sequential (should NOT fail):
 *     k6 run --vus 1 --iterations 20 k6/load_test.js
 *
 *   Concurrent (WILL fail with: Cannot commit when autoCommit is enabled):
 *     k6 run --vus 30 --iterations 120 k6/load_test.js
 *
 *   Ramp-up (gradual pressure, watch dashboard):
 *     k6 run --stage 10s:1,30s:30,10s:0 k6/load_test.js
 */

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter } from 'k6/metrics';

const errors   = new Counter('em_errors');
const successes = new Counter('em_successes');

export const options = {
  // Default: concurrent burst — change to vus:1 for sequential demo
  vus:        30,
  iterations: 120,
};

export default function () {
  const product  = `Product-${__VU}-${__ITER}`;
  const quantity = Math.floor(Math.random() * 10) + 1;

  const res = http.post(
    `http://localhost:8080/api/buggy/order?product=${product}&quantity=${quantity}`
  );

  const ok = check(res, {
    'status 200': (r) => r.status === 200,
    'no autocommit error': (r) => !r.body.includes('autoCommit'),
  });

  if (!ok || res.status !== 200) {
    errors.add(1);
    console.error(`[FAIL] VU=${__VU} ITER=${__ITER} status=${res.status} body=${res.body}`);
  } else {
    successes.add(1);
  }

  sleep(0.05); // tiny pause so logs stay readable
}

export function handleSummary(data) {
  const total  = data.metrics.iterations?.values?.count  ?? 0;
  const failed = data.metrics.em_errors?.values?.count   ?? 0;
  const passed = data.metrics.em_successes?.values?.count ?? 0;

  console.log('\n══════════════════════════════════════');
  console.log(' EntityManager Bug — Test Summary');
  console.log('══════════════════════════════════════');
  console.log(` Total requests : ${total}`);
  console.log(` Successes      : ${passed}`);
  console.log(` Failures       : ${failed}`);
  console.log(` Failure rate   : ${total ? ((failed/total)*100).toFixed(1) : 0}%`);
  console.log('══════════════════════════════════════\n');

  return {};
}
