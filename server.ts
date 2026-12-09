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

const PORT = 3000;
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
