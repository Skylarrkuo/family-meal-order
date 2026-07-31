import { readFile, writeFile } from 'node:fs/promises'
import { resolve } from 'node:path'

const root = resolve(import.meta.dirname, '../..')
const manifest = JSON.parse(await readFile(resolve(root, 'static/vue/.vite/manifest.json'), 'utf8'))
const entry = manifest['src/main.js']

if (!entry) throw new Error('Vite manifest does not contain src/main.js')

const styles = (entry.css || [])
  .map(file => `    <link rel="stylesheet" href="/static/vue/${file}">`)
  .join('\n')

const template = `<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
    <meta name="theme-color" content="#7C3AED">
    <meta name="csrf-token" content="{{ csrf_token }}">
    <title>双人份 · Deux</title>
${styles}
</head>
<body>
    <div id="app"></div>
    <script type="module" src="/static/vue/${entry.file}"></script>
</body>
</html>
`

await writeFile(resolve(root, 'templates/app.html'), template, 'utf8')
console.log('Generated templates/app.html from Vite manifest')
