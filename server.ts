import express from 'express';
import type { NextFunction, Request, Response } from 'express';
import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import multer from 'multer';
import { GoogleGenAI, Type } from '@google/genai';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = process.env.NODE_ENV === 'production' ? Number(process.env.PORT) || 3000 : 3000;
const UPLOAD_ROOT = path.resolve(__dirname, 'uploads', 'clips');
const PROMO_ROOT = path.resolve(__dirname, 'public', 'promo');
const PROMO_FILES = new Map<string, string>([
  ['saudi-wrestling-news-promo-vertical.mp4', 'saudi-wrestling-news-promo-9x16.mp4'],
  ['saudi-wrestling-news-promo-landscape.mp4', 'saudi-wrestling-news-promo-16x9.mp4'],
]);
fs.mkdirSync(UPLOAD_ROOT, { recursive: true });
fs.mkdirSync(PROMO_ROOT, { recursive: true });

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

  app.get('/promo', (_req: Request, res: Response) => {
    res.type('html').send(`<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>الإعلان الرسمي (صوت وصورة) — Saudi Wrestling News</title>
  <style>
    * { box-sizing: border-box; }
    body {
      margin: 0;
      background: radial-gradient(circle at top center, #2a0a12 0%, #0A0B0E 48%);
      color: #F4F4F5;
      font-family: system-ui, -apple-system, 'Segoe UI', sans-serif;
      padding: 24px 16px 48px;
      line-height: 1.6;
    }
    .container { max-width: 1080px; margin: 0 auto; }
    .topbar {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 16px;
      margin-bottom: 28px;
      padding: 18px 20px;
      background: rgba(18, 20, 26, 0.9);
      border: 1px solid #27272A;
      border-radius: 18px;
    }
    .brand { display: flex; align-items: center; gap: 14px; }
    .brand img {
      width: 56px;
      height: 56px;
      border-radius: 14px;
      border: 1px solid #F59E0B55;
      object-fit: cover;
    }
    .brand h1 { margin: 0; font-size: 21px; color: #FFFFFF; }
    .brand p { margin: 4px 0 0; font-size: 13px; color: #A1A1AA; }
    .nav-actions { display: flex; flex-wrap: wrap; gap: 10px; }
    .btn-ghost {
      color: #F4F4F5;
      text-decoration: none;
      border: 1px solid #3F3F46;
      background: #18181B;
      padding: 10px 16px;
      border-radius: 10px;
      font-size: 13px;
      font-weight: 600;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(310px, 1fr));
      gap: 20px;
      align-items: start;
    }
    .card {
      background: #12141A;
      border: 1px solid #27272A;
      border-radius: 20px;
      padding: 20px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .tag {
      display: inline-block;
      align-self: flex-start;
      background: rgba(245, 158, 11, 0.14);
      color: #FBBF24;
      border: 1px solid rgba(245, 158, 11, 0.35);
      padding: 4px 10px;
      border-radius: 8px;
      font-size: 12px;
      font-weight: 700;
    }
    .card h2 { margin: 0; font-size: 18px; color: #FFFFFF; }
    .meta { margin: 0; font-size: 13px; color: #A1A1AA; }
    .video-wrap {
      width: 100%;
      background: #050608;
      border: 1px solid #27272A;
      border-radius: 14px;
      overflow: hidden;
      display: flex;
      justify-content: center;
      align-items: center;
    }
    video.vertical {
      width: 100%;
      max-height: 520px;
      aspect-ratio: 9 / 16;
      object-fit: contain;
      background: #000;
    }
    video.landscape {
      width: 100%;
      aspect-ratio: 16 / 9;
      object-fit: contain;
      background: #000;
    }
    .actions { display: flex; flex-direction: column; gap: 10px; }
    .btn-primary {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      background: linear-gradient(135deg, #E11D48, #BE123C);
      color: #FFFFFF;
      text-decoration: none;
      font-weight: 700;
      font-size: 14px;
      padding: 12px 16px;
      border-radius: 12px;
    }
    .btn-secondary {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      background: #18181B;
      color: #E4E4E7;
      border: 1px solid #27272A;
      text-decoration: none;
      font-weight: 600;
      font-size: 13px;
      padding: 10px 14px;
      border-radius: 12px;
    }
    .summary {
      margin-top: 24px;
      background: #12141A;
      border: 1px solid #27272A;
      border-radius: 18px;
      padding: 20px;
    }
    .summary h3 { margin: 0 0 12px; font-size: 16px; color: #F59E0B; }
    .summary ul { margin: 0; padding-right: 20px; color: #D4D4D8; font-size: 14px; }
    .summary li { margin-bottom: 6px; }
  </style>
</head>
<body>
  <div class="container">
    <div class="topbar">
      <div class="brand">
        <img src="/pwa-512x512.png" alt="Saudi Wrestling News" />
        <div>
          <h1>الإعلان الرسمي (صوت وصورة) — Saudi Wrestling News</h1>
          <p>فيديو تعريفي كامل بتعليق صوتي عربي ومؤثرات حلبة يشرح كل مميزات التطبيق وينتهي بـ «قريباً».</p>
        </div>
      </div>
      <div class="nav-actions">
        <a href="/store-kit" class="btn-ghost">حزمة صور المتجر والترويج</a>
        <a href="/" class="btn-ghost">العودة للتطبيق</a>
      </div>
    </div>

    <div class="grid">
      <article class="card">
        <span class="tag">9:16 عمودي — تيك توك · ريلز · شورتس · سناب</span>
        <h2>النسخة الطولية للمنصات العمودية</h2>
        <p class="meta">الدقة: 720×1280 • المدة: 53.6 ثانية • صيغة MP4 جاهزة للنشر</p>
        <div class="video-wrap">
          <video class="vertical" controls playsinline preload="metadata" src="/promo/saudi-wrestling-news-promo-vertical.mp4#t=0.5"></video>
        </div>
        <div class="actions">
          <a href="/promo/download/saudi-wrestling-news-promo-vertical.mp4" class="btn-primary">تحميل النسخة الطولية (MP4)</a>
          <a href="/promo/saudi-wrestling-news-promo-vertical.mp4" target="_blank" rel="noopener" class="btn-secondary">فتح الفيديو في نافذة مستقلة</a>
        </div>
      </article>

      <article class="card">
        <span class="tag">16:9 عرضي — منصة X · يوتيوب · فيسبوك</span>
        <h2>النسخة العرضية للشاشات العريضة</h2>
        <p class="meta">الدقة: 1280×720 • المدة: 53.6 ثانية • صيغة MP4 جاهزة للنشر</p>
        <div class="video-wrap">
          <video class="landscape" controls playsinline preload="metadata" src="/promo/saudi-wrestling-news-promo-landscape.mp4#t=0.5"></video>
        </div>
        <div class="actions">
          <a href="/promo/download/saudi-wrestling-news-promo-landscape.mp4" class="btn-primary">تحميل النسخة العرضية (MP4)</a>
          <a href="/promo/saudi-wrestling-news-promo-landscape.mp4" target="_blank" rel="noopener" class="btn-secondary">فتح الفيديو في نافذة مستقلة</a>
        </div>
      </article>
    </div>

    <section class="summary">
      <h3>محتوى الإعلان المشروح في الفيديو</h3>
      <ul>
        <li><strong>المقدمة:</strong> تقديم منصة Saudi Wrestling News لمتابعة عالم المصارعة الحرة باللغة العربية.</li>
        <li><strong>الأخبار والنتائج:</strong> تغطية فورية لأخبار وعروض WWE وAEW وNXT وNJPW وTNA لحظة بلحظة.</li>
        <li><strong>قسم اللقطات:</strong> رفع ومشاهدة أقوى لقطات الحلبة بجودة عالية عبر مشغل فيديو مدمج وسريع.</li>
        <li><strong>المجتمع والتخصيص:</strong> نشر التحديثات، الإعجاب، إعادة النشر، التعليقات، الحفظ، المتابعة، تسجيل سريع بالبريد أو حساب جوجل، مع دعم الوضع الليلي والنهاري.</li>
        <li><strong>الخاتمة:</strong> شاشة ختامية بالشعار الذهبي وعبارة «تطبيق سعودي ريسلنغ نيوز... قريباً».</li>
      </ul>
    </section>
  </div>
</body>
</html>`);
  });

  app.get('/promo/download/:filename', (req: Request, res: Response) => {
    const filename = path.basename(req.params.filename || '');
    const downloadName = PROMO_FILES.get(filename);
    if (!downloadName) {
      res.status(404).json({ error: 'الفيديو المطلوب غير موجود.' });
      return;
    }
    const filePath = path.join(PROMO_ROOT, filename);
    if (!fs.existsSync(filePath)) {
      res.status(404).json({ error: 'ملف الفيديو غير متوفر حالياً.' });
      return;
    }
    res.download(filePath, downloadName);
  });

  app.use(
    '/promo',
    express.static(PROMO_ROOT, {
      maxAge: '7d',
      acceptRanges: true,
      index: false,
    })
  );

  app.get('/api/health', (_req: Request, res: Response) => {
    res.json({ ok: true });
  });

  const AI_REPORTERS = [
    {
      botId: 'ai_ring_insider',
      name: 'مراسل الحلبة AI',
      handle: 'ai_ring_insider',
      promotionFocus: 'WWE',
      specialty: 'الأخبار العاجلة والكواليس في عروض Raw و SmackDown والمهرجانات الكبرى',
    },
    {
      botId: 'ai_elite_pulse',
      name: 'نبض النخبة AI',
      handle: 'ai_elite_pulse',
      promotionFocus: 'AEW',
      specialty: 'تغطية AEW و NJPW والتعاقدات الجديدة ونزالات النخبة',
    },
    {
      botId: 'ai_saudi_arena',
      name: 'ملعب السعودية AI',
      handle: 'ai_saudi_arena',
      promotionFocus: 'WWE',
      specialty: 'تغطية عروض المصارعة في المملكة العربية السعودية ومواسم الرياض وجدة',
    },
    {
      botId: 'ai_tactics_lab',
      name: 'محلل النزالات AI',
      handle: 'ai_tactics_lab',
      promotionFocus: 'NXT',
      specialty: 'التحليل الفني للنزالات والسيناريوهات وصعود نجوم NXT و TNA',
    },
  ];

  app.post('/api/ai/generate-news', async (req: Request, res: Response) => {
    const apiKey = process.env.GEMINI_API_KEY?.trim();
    if (!apiKey) {
      res.status(503).json({
        error: 'خدمة الذكاء الاصطناعي غير مفعلة على الخادم حالياً (مفتاح GEMINI_API_KEY غير مضبوط).',
      });
      return;
    }

    const body = (req.body || {}) as {
      reporterId?: string;
      topic?: string;
      count?: number;
    };
    const requestedCount = Math.min(4, Math.max(1, Number(body.count) || 3));
    const requestedReporter = (body.reporterId || '').trim();
    const customTopic = (body.topic || '').trim().slice(0, 180);

    const activeReporters = requestedReporter && requestedReporter !== 'all'
      ? AI_REPORTERS.filter((r) => r.botId === requestedReporter)
      : AI_REPORTERS;

    if (activeReporters.length === 0) {
      res.status(400).json({ error: 'حساب المراسل الآلي المحدد غير موجود.' });
      return;
    }

    try {
      const ai = new GoogleGenAI({
        apiKey,
        httpOptions: {
          headers: {
            'User-Agent': 'aistudio-build',
          },
        },
      });

      const reporterListText = activeReporters
        .map((r) => `- botId: "${r.botId}" | الاسم: ${r.name} | التخصص: ${r.specialty} | الاتحاد المفضل: ${r.promotionFocus}`)
        .join('\n');

      const promptText = `أنت مدير غرفة أخبار مصارعة عربية احترافية لمنصة Saudi Wrestling News.
المطلوب: أنشئ ${requestedCount} منشورات إخبارية/تحليلية قصيرة ومشوّقة باللغة العربية لكي تنشرها حسابات الذكاء الاصطناعي التالية:
${reporterListText}

${customTopic ? `الموضوع المطلوب التركيز عليه: ${customTopic}` : 'اختر مواضيع متنوعة وحديثة عن أخبار المصارعة العالمية، عروض WWE/AEW/NXT، استضافات المملكة للمهرجانات، وتحليلات النزالات والألقاب.'}

شروط كل منشور:
1. botId يجب أن يطابق تماماً أحد معرفات المراسلين أعلاه.
2. promotion يجب أن يكون واحداً من: WWE, AEW, NXT, NJPW, TNA, عام.
3. category يجب أن يكون واحداً من: breaking, analysis, rumor.
4. content يجب أن يكون باللغة العربية، أسلوب صحفي جذاب ومختصر مناسب لمنصة أخبار سريعة (بين 90 و 340 حرفاً، وبحد أقصى 550 حرفاً) مع وسوم (#) مناسبة دون مبالغة.
5. لا تخترع نتائج مباريات تاريخية زائفة؛ ركز على التحليل والتوقعات والأجواء العامة والتغطية التحريرية.`;

      const response = await ai.models.generateContent({
        model: 'gemini-4-hydrogen',
        contents: promptText,
        config: {
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.ARRAY,
            items: {
              type: Type.OBJECT,
              properties: {
                botId: { type: Type.STRING },
                promotion: { type: Type.STRING },
                category: { type: Type.STRING },
                content: { type: Type.STRING },
              },
              required: ['botId', 'promotion', 'category', 'content'],
            },
          },
        },
      });

      const rawText = response.text?.trim();
      if (!rawText) {
        res.status(502).json({ error: 'لم يُرجع نموذج الذكاء الاصطناعي محتوى نصياً.' });
        return;
      }

      const parsed = JSON.parse(rawText) as Array<{
        botId?: string;
        promotion?: string;
        category?: string;
        content?: string;
      }>;

      if (!Array.isArray(parsed) || parsed.length === 0) {
        res.status(502).json({ error: 'تعذر تحليل استجابة الذكاء الاصطناعي.' });
        return;
      }

      const validPromotions = new Set(['WWE', 'AEW', 'NXT', 'NJPW', 'TNA', 'عام']);
      const validCategories = new Set(['breaking', 'analysis', 'rumor']);

      const normalized = parsed
        .map((item, idx) => {
          const fallbackBot = activeReporters[idx % activeReporters.length];
          const bot = activeReporters.find((r) => r.botId === item.botId) || fallbackBot;
          const promotion = validPromotions.has(item.promotion || '') ? item.promotion! : bot.promotionFocus;
          const category = validCategories.has(item.category || '') ? item.category! : 'analysis';
          const content = (item.content || '').trim().slice(0, 580);
          return {
            botId: bot.botId,
            promotion,
            category,
            content,
          };
        })
        .filter((item) => item.content.length >= 10);

      if (normalized.length === 0) {
        res.status(502).json({ error: 'جاءت المنشورات المولدة فارغة. يرجى المحاولة مرة أخرى.' });
        return;
      }

      res.json({ posts: normalized });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'فشل الاتصال بخدمة الذكاء الاصطناعي.';
      res.status(500).json({ error: message });
    }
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
      <div style="display:flex;flex-wrap:wrap;gap:10px;">
        <a href="/promo" style="background:#E11D48;color:#fff;text-decoration:none;padding:10px 16px;border-radius:10px;font-size:13px;font-weight:700;">فيديوهات الإعلان الرسمي (صوت وصورة — قريباً)</a>
        <a href="/" style="color:#F4F4F5;text-decoration:none;border:1px solid #27272A;padding:10px 16px;border-radius:10px;font-size:13px;font-weight:600;">العودة للتطبيق</a>
      </div>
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
