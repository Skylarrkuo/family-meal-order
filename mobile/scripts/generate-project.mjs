import { createHash } from 'node:crypto'
import { readFile, writeFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import bubblewrap from '@bubblewrap/core'

const { TwaGenerator, TwaManifest, ConsoleLog } = bubblewrap
const root = resolve(import.meta.dirname, '..')
const manifestPath = resolve(root, 'twa-manifest.json')
const productionConfig = JSON.parse(await readFile(manifestPath, 'utf8'))
const assetBaseUrl = (process.env.TWA_ASSET_BASE_URL || 'https://dc.starin.top').replace(/\/$/, '')

const generationConfig = {
  ...productionConfig,
  webManifestUrl: `${assetBaseUrl}/manifest.webmanifest`,
  iconUrl: `${assetBaseUrl}/static/pwa/icon-512.png`,
  maskableIconUrl: `${assetBaseUrl}/static/pwa/icon-maskable-512.png`,
}

const manifest = new TwaManifest(generationConfig)
const validationError = manifest.validate()
if (validationError) throw new Error(`TWA 配置无效：${validationError}`)

const generator = new TwaGenerator()
await generator.removeTwaProject(root)
await generator.createTwaProject(root, manifest, new ConsoleLog('Generating TWA'))

// The local asset server is only a generation aid. Never leave it in Android resources.
if (assetBaseUrl !== `https://${productionConfig.host}`) {
  const gradlePath = resolve(root, 'app/build.gradle')
  const gradle = await readFile(gradlePath, 'utf8')
  await writeFile(
    gradlePath,
    gradle.replace(
      `${assetBaseUrl}/manifest.webmanifest`,
      productionConfig.webManifestUrl,
    ),
    'utf8',
  )
}

const checksum = createHash('sha1').update(await readFile(manifestPath)).digest('hex')
await writeFile(resolve(root, 'manifest-checksum.txt'), checksum, 'utf8')

console.log(`Android 工程已生成：${productionConfig.packageId} → https://${productionConfig.host}${productionConfig.startUrl}`)
if (assetBaseUrl !== `https://${productionConfig.host}`) {
  console.log(`本次仅从 ${assetBaseUrl} 读取构建素材；Android 运行地址仍为正式域名。`)
}
