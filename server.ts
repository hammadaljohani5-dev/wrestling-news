import express from 'express';
import type { NextFunction, Request, Response } from 'express';
import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import multer from 'multer';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = process.env.NODE_ENV === 'production' ? Number(process.env.PORT) || 3000 : 3000;
const UPLOAD_ROOT = path.resolve(__dirname, 'uploads', 'clips');
fs.mkdirSync(UPLOAD_ROOT, { recursive: true });

const ALLOWED_VIDEO_EXTS = new Set(['.mp4', '.webm', '.mov', '.m4v']);
const ALLOWED_IMAGE_EXTS = new Set(['.jpg', '.jpeg', '.png', '.webp']);
const ALLOWED_EXTS = new Set([...ALLOWED_VIDEO_EXTS, ...ALLOWED_IMAGE_EXTS]);

const storage = multer.diskStorage({
  destination: (_req, _file, cb) => {
    cb(null, UPLOAD_ROOT);
  },
  filename: (_req, file, cb) => {
    const ext = path.extname(file.originalname || '').toLowerCase();
    const safeExt = ALLOWED_EXTS.has(ext) ? ext : '.mp4';
    const token = crypto.randomBytes(6).toString('hex');
    cb(null, `clip_${Date.now()}_${token}${safeExt}`);
  },
});

const upload = multer({
  storage,
  limits: {
    fileSize: 35 * 1024 * 1024, // 35 MB max
  },
  fileFilter: (_req, file, cb) => {
    const ext = path.extname(file.originalname || '').toLowerCase();
    const mime = (file.mimetype || '').toLowerCase();
    const validMime =
      mime.startsWith('video/') ||
      mime.startsWith('image/');
    if (ALLOWED_EXTS.has(ext) && validMime) {
      cb(null, true);
    } else {
      cb(new Error('صيغة الملف غير مدعومة. يرجى رفع فيديو (MP4, WebM, MOV) أو صورة (JPG, PNG, WebP).'));
    }
  },
});

async function startServer() {
  const app = express();

  app.use(express.json({ limit: '1mb' }));

  // Serve Web App Manifest with CORS for PWABuilder & store packagers
  app.get(['/manifest.webmanifest', '/manifest.json'], (_req: Request, res: Response) => {
    const manifestPath = path.resolve(__dirname, process.env.NODE_ENV === 'production' ? 'dist' : 'public', 'manifest.webmanifest');
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Content-Type', 'application/manifest+json; charset=utf-8');
    res.sendFile(manifestPath);
  });

  // Serve Android Digital Asset Links for Google Play TWA full-screen verification
  app.get('/.well-known/assetlinks.json', (_req: Request, res: Response) => {
    const assetLinksPath = path.resolve(
      __dirname,
      process.env.NODE_ENV === 'production' ? 'dist' : 'public',
      '.well-known',
      'assetlinks.json'
    );
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.sendFile(assetLinksPath);
  });

  // Serve uploaded wrestling clips & images with byte-range support
  app.use(
    '/uploads',
    express.static(path.resolve(__dirname, 'uploads'), {
      maxAge: '7d',
      acceptRanges: true,
    })
  );

  app.get('/api/health', (_req: Request, res: Response) => {
    res.json({ ok: true });
  });

  app.get('/store-kit', (_req: Request, res: Response) => {
    const sections = [
      {
        heading: '1. لقطات الواجهة للمراجعة والرفع على المتاجر (App Review & Stores)',
        items: [
          {
            title: 'واجهة الأخبار الرئيسية (عربي)',
            file: '/src/assets/images/review_ui_feed_1796828849983.jpg',
            name: 'wrestling-news-review-feed.jpg',
          },
          {
            title: 'واجهة نشر خبر ورفع فيديو (عربي)',
            file: '/src/assets/images/review_ui_compose_1796828851808.jpg',
            name: 'wrestling-news-review-compose.jpg',
          },
          {
            title: 'لقطة المتجر 1 — الشاشة الرئيسية',
            file: '/src/assets/images/store_screen_home_1796828206038.jpg',
            name: 'wrestling-news-screenshot-1-home.jpg',
          },
          {
            title: 'لقطة المتجر 2 — صفحة اللقطات',
            file: '/src/assets/images/store_screen_clips_1796828205324.jpg',
            name: 'wrestling-news-screenshot-2-clips.jpg',
          },
          {
            title: 'لقطة المتجر 3 — الاستكشاف والترند',
            file: '/src/assets/images/store_screen_explore_1796828208486.jpg',
            name: 'wrestling-news-screenshot-3-explore.jpg',
          },
          {
            title: 'لقطة المتجر 4 — النشر ورفع اللقطات',
            file: '/src/assets/images/store_screen_compose_1796828208488.jpg',
            name: 'wrestling-news-screenshot-4-compose.jpg',
          },
        ],
      },
      {
        heading: '2. صور الترويج لمنصتي X وتيك توك (Social & TikTok Ads)',
        items: [
          {
            title: 'بانر الترويج لمنصة X / تويتر (16:9)',
            file: '/src/assets/images/promo_x_card_1796828850534.jpg',
            name: 'wrestling-news-promo-x-16x9.jpg',
          },
          {
            title: 'بوستر تيك توك / ريلز — الأخبار العاجلة (9:16)',
            file: '/src/assets/images/ad_poster_breaking_1796828670347.jpg',
            name: 'wrestling-news-tiktok-breaking-9x16.jpg',
          },
          {
            title: 'بوستر تيك توك / ريلز — لقطات المصارعة (9:16)',
            file: '/src/assets/images/ad_poster_clips_1796828670730.jpg',
            name: 'wrestling-news-tiktok-clips-9x16.jpg',
          },
          {
            title: 'بوستر تيك توك الترويجي (9:16)',
            file: '/src/assets/images/promo_tiktok_vertical_1796828851268.jpg',
            name: 'wrestling-news-promo-tiktok-9x16.jpg',
          },
          {
            title: 'تصميم مربع للمنشورات (1:1)',
            file: '/src/assets/images/ad_square_social_1796828670741.jpg',
            name: 'wrestling-news-social-square-1x1.jpg',
          },
          {
            title: 'بانر المجتمع والأخبار (16:9)',
            file: '/src/assets/images/ad_banner_community_1796828671274.jpg',
            name: 'wrestling-news-community-16x9.jpg',
          },
        ],
      },
      {
        heading: '3. أصول المتجر الرسمية (Feature Graphic & App Icon)',
        items: [
          {
            title: 'البانر الدعائي للمتجر (16:9)',
            file: '/src/assets/images/promo_feature_graphic_1796828142436.jpg',
            name: 'wrestling-news-feature-graphic.jpg',
          },
          {
            title: 'بوستر عرض الأخبار للمتجر',
            file: '/src/assets/images/promo_store_feed_1796828141766.jpg',
            name: 'wrestling-news-store-feed.jpg',
          },
          {
            title: 'بوستر عرض اللقطات للمتجر',
            file: '/src/assets/images/promo_store_clips_1796828141607.jpg',
            name: 'wrestling-news-store-clips.jpg',
          },
          {
            title: 'بوستر الملف الشخصي للمتجر',
            file: '/src/assets/images/promo_store_profile_1796828142204.jpg',
            name: 'wrestling-news-store-profile.jpg',
          },
          {
            title: 'أيقونة التطبيق الرسمية (512×512 PNG)',
            file: '/pwa-512x512.png',
            name: 'wrestling-news-icon-512.png',
          },
        ],
      },
    ];

    const sectionsHtml = sections
      .map(
        (section) => `
      <section style="margin-bottom:36px;">
        <h2 style="margin:0 0 16px 0;font-size:18px;color:#F59E0B;border-bottom:1px solid #27272A;padding-bottom:8px;">${section.heading}</h2>
        <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:16px;">
          ${section.items
            .map(
              (item) => `
            <div style="background:#12141A;border:1px solid #27272A;border-radius:16px;padding:16px;display:flex;flex-direction:column;gap:12px;">
              <div style="font-weight:700;font-size:14px;color:#F4F4F5;">${item.title}</div>
              <img src="${item.file}" alt="${item.title}" style="width:100%;max-height:360px;object-fit:contain;border-radius:10px;background:#0A0B0E;" />
              <a href="${item.file}" download="${item.name}" style="display:inline-flex;align-items:center;justify-content:center;background:#E11D48;color:#fff;text-decoration:none;font-weight:700;font-size:13px;padding:10px 16px;border-radius:10px;">تحميل الصورة</a>
            </div>`
            )
            .join('')}
        </div>
      </section>`
      )
      .join('');

    res.type('html').send(`<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>حزمة الترويج والنشر — Wrestling News</title>
</head>
<body style="margin:0;background:#0A0B0E;color:#F4F4F5;font-family:system-ui,-apple-system,sans-serif;padding:24px;">
  <div style="max-width:1100px;margin:0 auto;">
    <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px;margin-bottom:28px;">
      <div>
        <h1 style="margin:0 0 6px 0;font-size:24px;">صور المراجعة والترويج — Wrestling News</h1>
        <p style="margin:0;color:#A1A1AA;font-size:14px;">اضغط على «تحميل الصورة» أسفل أي صورة لحفظها مباشرة على جهازك.</p>
      </div>
      <a href="/" style="color:#F4F4F5;text-decoration:none;border:1px solid #27272A;padding:10px 16px;border-radius:10px;font-size:13px;font-weight:600;">العودة للتطبيق</a>
    </div>
    ${sectionsHtml}
  </div>
</body>
</html>`);
  });

  app.post('/api/upload-clip', (req: Request, res: Response, next: NextFunction) => {
    upload.single('clip')(req, res, (err: unknown) => {
      if (err) {
        const message =
          err instanceof multer.MulterError && err.code === 'LIMIT_FILE_SIZE'
            ? 'حجم الملف يتجاوز الحد المسموح (35 ميجابايت).'
            : err instanceof Error
              ? err.message
              : 'تعذر رفع الملف.';
        res.status(400).json({ error: message });
        return;
      }
      if (!req.file) {
        res.status(400).json({ error: 'لم يتم اختيار أي ملف للرفع.' });
        return;
      }

      const ext = path.extname(req.file.filename).toLowerCase();
      const mediaKind = ALLOWED_IMAGE_EXTS.has(ext) ? 'image' : 'video';
      res.status(201).json({
        url: `/uploads/clips/${req.file.filename}`,
        mediaKind,
        size: req.file.size,
      });
    });
  });

  app.use((err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    const message = err instanceof Error ? err.message : 'Internal server error';
    res.status(500).json({ error: message });
  });

  const httpServer = http.createServer(app);
  const isProd = process.env.NODE_ENV === 'production';

  if (!isProd) {
    app.get('/dev-sw.js', (_req: Request, res: Response) => {
      res.type('application/javascript').send(
        `self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', async () => {
  const keys = await caches.keys();
  await Promise.all(keys.map((k) => caches.delete(k)));
  await self.registration.unregister();
});`
      );
    });
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: { server: httpServer },
        ws: { server: httpServer },
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req: Request, res: Response) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  httpServer.listen(PORT, '0.0.0.0', () => {
    console.log(`Wrestling News server running on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
