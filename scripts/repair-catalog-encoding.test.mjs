import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { mojibake, readCatalog, repairMetadata, repairSql } from './repair-catalog-encoding.mjs'

const seed = readFileSync(new URL('../backend/src/main/resources/db/manual/seed-assets.sql', import.meta.url), 'utf8')
const catalog = readCatalog(seed)

test('seed explicitly uses UTF-8 and provides the canonical Korean catalogue', () => {
  assert.ok(seed.indexOf('SET NAMES utf8mb4;') < seed.indexOf('INSERT INTO assets'))
  assert.equal(catalog.length, 48)
  assert.deepEqual(catalog[0], { symbol: 'CSME', name: '코스모 에너지', category: '에너지' })
})

test('repairs recognized metadata while preserving all game facts and custom names', () => {
  const progress = { currentMonth: 7, cash: 123456, histories: { '1': [{ month: 1, price: 84200 }] },
    trades: [{ assetId: '1', side: 'buy', quantity: 3 }], eventChain: { discoveredNews: { n01: 2 } },
    assets: [{ id: '1', symbol: 'CSME', name: mojibake('코스모 에너지'), category: mojibake('에너지'), price: 78160 },
      { id: '2', symbol: 'SLPW', name: '사용자 정의 이름', category: '에너지', price: 51000 }] }
  const repaired = repairMetadata(progress, catalog)
  assert.equal(repaired.assets[0].name, '코스모 에너지')
  assert.equal(repaired.assets[0].category, '에너지')
  assert.equal(repaired.assets[1].name, '사용자 정의 이름')
  assert.deepEqual(repaired, { ...progress, assets: [{ ...progress.assets[0], name: '코스모 에너지', category: '에너지' }, progress.assets[1]] })
  assert.equal(progress.assets[0].name, mojibake('코스모 에너지'))
  assert.deepEqual(repairMetadata(repaired, catalog), repaired)
})

test('SQL uses one transaction and conditionally changes name/category paths only', () => {
  const sql = repairSql(catalog)
  assert.match(sql, /START TRANSACTION;/)
  assert.match(sql, /COMMIT;$/)
  assert.match(sql, /AND BINARY asset_name = BINARY/)
  assert.match(sql, /JSON_SET\(progress_data, REPLACE/)
  assert.doesNotMatch(sql, /DELETE|TRUNCATE|DROP|\.cash|\.price|\.histories|\.trades/)
  assert.doesNotMatch(sql, /[^\x00-\x7f]/)
})
