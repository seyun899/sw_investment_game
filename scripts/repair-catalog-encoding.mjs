import { execFileSync } from 'node:child_process'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const mysqlCommand = 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql --default-character-set=utf8mb4 --batch --raw --skip-column-names -uroot "$MYSQL_DATABASE"'

export function readCatalog(sql) {
  const entries = [...sql.matchAll(/(?:SELECT|UNION ALL SELECT) '([^']+)'(?: AS symbol)?, '([^']+)'(?: AS asset_name)?, '([^']+)'(?: AS category)?/g)]
    .map(match => ({ symbol: match[1], name: match[2], category: match[3] }))
  if (!entries.length || new Set(entries.map(item => item.symbol)).size !== entries.length
    || entries.some(item => !/^[A-Z0-9]{1,6}$/.test(item.symbol))) throw new Error('Unrecognized seed catalogue format')
  return entries
}

export function mojibake(text) {
  return new TextDecoder('windows-1252').decode(Buffer.from(text, 'utf8'))
}

export function repairMetadata(progress, catalog) {
  const result = structuredClone(progress)
  const bySymbol = new Map(catalog.map(item => [item.symbol, item]))
  for (const asset of result?.assets ?? []) {
    const canonical = bySymbol.get(asset.symbol)
    if (!canonical) continue
    for (const field of ['name', 'category']) {
      if (asset[field] !== canonical[field] && asset[field] === mojibake(canonical[field])) asset[field] = canonical[field]
    }
  }
  return result
}

const utf8 = text => `CONVERT(UNHEX('${Buffer.from(text, 'utf8').toString('hex')}') USING utf8mb4)`

export function repairSql(catalog) {
  const queries = ['SET NAMES utf8mb4;', 'START TRANSACTION;']
  for (const item of catalog) {
    for (const field of ['name', 'category']) {
      if (item[field] === mojibake(item[field])) continue
      const column = field === 'name' ? 'asset_name' : 'category'
      const good = utf8(item[field]), bad = utf8(mojibake(item[field]))
      queries.push(`UPDATE assets SET ${column} = ${good} WHERE symbol = '${item.symbol}' AND BINARY ${column} = BINARY ${bad};`)
      const symbolPath = `JSON_SEARCH(progress_data, 'one', '${item.symbol}', NULL, '$.assets[*].symbol')`
      const fieldPath = `REPLACE(JSON_UNQUOTE(${symbolPath}), '.symbol', '.${field}')`
      // Update just the matching metadata path in the latest row, preserving concurrent trades/settlements.
      queries.push(`UPDATE games SET progress_data = JSON_SET(progress_data, ${fieldPath}, ${good}) WHERE ${symbolPath} IS NOT NULL AND BINARY JSON_UNQUOTE(JSON_EXTRACT(progress_data, ${fieldPath})) = BINARY ${bad};`)
    }
  }
  return [...queries, 'COMMIT;'].join('\n')
}

function docker(args, options = {}) {
  return execFileSync('docker', ['compose', 'exec', '-T', 'mysql', 'sh', '-c', ...args],
    { cwd: root, maxBuffer: 128 * 1024 * 1024, ...options })
}

function rows(sql) {
  return docker([mysqlCommand], { input: `SET NAMES utf8mb4;\n${sql}`, encoding: 'utf8' })
    .trim().split('\n').filter(Boolean).map(line => JSON.parse(line))
}

function readState(catalog) {
  const assets = rows("SELECT JSON_OBJECT('id',id,'symbol',symbol,'name',asset_name,'category',category) FROM assets;")
  const games = rows("SELECT JSON_OBJECT('id',BIN_TO_UUID(id),'progress',progress_data) FROM games;")
  const bySymbol = new Map(catalog.map(item => [item.symbol, item]))
  const damagedAssets = assets.filter(asset => {
    const expected = bySymbol.get(asset.symbol)
    return expected && ['name', 'category'].some(field => asset[field] !== expected[field] && asset[field] === mojibake(expected[field]))
  })
  const damagedGames = games.filter(game => JSON.stringify(game.progress) !== JSON.stringify(repairMetadata(game.progress, catalog)))
  return { damagedAssets: damagedAssets.length, damagedGames: damagedGames.length }
}

function main() {
  const catalog = readCatalog(readFileSync(resolve(root, 'backend/src/main/resources/db/manual/seed-assets.sql'), 'utf8'))
  const before = readState(catalog)
  if (!process.argv.includes('--apply')) {
    console.log(JSON.stringify({ ...before, applied: false, hint: 'Use --apply to back up and repair recognized metadata only.' }))
    return
  }
  if (before.damagedAssets === 0 && before.damagedGames === 0) {
    console.log(JSON.stringify({ ...before, applied: false, reason: 'Nothing to repair' }))
    return
  }
  const backupDirectory = resolve(root, 'backend/target/encoding-backups')
  mkdirSync(backupDirectory, { recursive: true })
  const backup = resolve(backupDirectory, `catalog-games-${new Date().toISOString().replace(/[:.]/g, '-')}.sql`)
  const dump = docker(['MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --default-character-set=utf8mb4 --single-transaction --no-tablespaces -uroot "$MYSQL_DATABASE" assets games'])
  writeFileSync(backup, dump)
  docker([mysqlCommand], { input: repairSql(catalog), encoding: 'utf8' })
  const after = readState(catalog)
  console.log(JSON.stringify({ before, after, applied: true, backup }))
  if (after.damagedAssets || after.damagedGames) throw new Error('Encoding repair verification failed')
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main()
