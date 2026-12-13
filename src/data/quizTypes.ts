export type QuizLevelId = 1 | 2 | 3 | 4;

export type QuizImageKey =
  | 'ring'
  | 'belt'
  | 'saudi'
  | 'cage'
  | 'news'
  | 'hof'
  | 'arena'
  | 'champ'
  | 'slam';

export const QUIZ_IMAGES: Record<QuizImageKey, string> = {
  ring: '/src/assets/images/quiz_ring_spotlight_1797201596899.jpg',
  belt: '/src/assets/images/quiz_championship_gold_1797201597988.jpg',
  saudi: '/src/assets/images/quiz_saudi_stadium_1797201597001.jpg',
  cage: '/src/assets/images/quiz_steel_cage_1797201597527.jpg',
  news: '/src/assets/images/quiz_news_desk_1797201597623.jpg',
  hof: '/src/assets/images/quiz_hall_of_fame_1797201598845.jpg',
  arena: '/src/assets/images/arena_hero_banner_1796821502724.jpg',
  champ: '/src/assets/images/clip_thumb_championship_1796821504276.jpg',
  slam: '/src/assets/images/clip_thumb_slam_1796821504120.jpg',
};

export interface QuizLevelInfo {
  id: QuizLevelId;
  title: string;
  subtitle: string;
  description: string;
  imageUrl: string;
  unlockRequirementText: string;
}

export const QUIZ_LEVELS: QuizLevelInfo[] = [
  {
    id: 1,
    title: 'المستوى 1 · صاعد الحلبة',
    subtitle: 'أساسيات أخبار النجوم والألقاب',
    description: 'اختبر معلوماتك في أشهر النجوم، الضربات القاضية، الفائزين بالرويال رامبل، وأبرز أحداث راسلمينيا.',
    imageUrl: QUIZ_IMAGES.ring,
    unlockRequirementText: 'مفتوح للجميع',
  },
  {
    id: 2,
    title: 'المستوى 2 · بطل العرض',
    subtitle: 'الانتقالات والعصابات وحقيبة المال',
    description: 'تحديات متوسطة حول انتقالات المصارعين، أشهر العصابات والفرق، صرف حقيبة موني إن ذا بانك، وسمر سلام.',
    imageUrl: QUIZ_IMAGES.belt,
    unlockRequirementText: 'تحدي متوسط',
  },
  {
    id: 3,
    title: 'المستوى 3 · الحدث الرئيسي',
    subtitle: 'عروض السعودية و AEW و NXT',
    description: 'تغطية خاصة لأحداث موسم الرياض وكراون جول في السعودية وأخبار اتحادات AEW و NXT و NJPW و TNA.',
    imageUrl: QUIZ_IMAGES.saudi,
    unlockRequirementText: 'تحدي المحترفين',
  },
  {
    id: 4,
    title: 'المستوى 4 · أسطورة الأخبار',
    subtitle: 'الأرقام القياسية وقاعة المشاهير',
    description: 'أسئلة نخبة الخبراء حول أطول فترات حمل الألقاب، أرقام قاعة المشاهير، النزالات الخاصة، وكواليس التاريخ.',
    imageUrl: QUIZ_IMAGES.hof,
    unlockRequirementText: 'أعلى مستوى خبرة',
  },
];

export interface QuizQuestion {
  id: string;
  level: QuizLevelId;
  promotion: string;
  topic: string;
  imageKey: QuizImageKey;
  imageUrl: string;
  question: string;
  options: [string, string, string, string];
  correctIndex: number;
  fact: string;
}

export type RawQuizTuple = [
  topic: string,
  promotion: string,
  imageKey: QuizImageKey,
  question: string,
  answer: string,
  wrong1: string,
  wrong2: string,
  wrong3: string,
  fact: string,
];

function deterministicHash(str: string): number {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

export function compileLevelQuestions(
  level: QuizLevelId,
  rows: RawQuizTuple[]
): QuizQuestion[] {
  return rows.map((row, idx) => {
    const [topic, promotion, imageKey, question, answer, wrong1, wrong2, wrong3, fact] = row;
    const id = `L${level}_${String(idx + 1).padStart(3, '0')}`;
    const pool = [answer, wrong1, wrong2, wrong3];
    const seed = deterministicHash(`${id}:${question}`);
    const shuffled = [...pool];
    let s = seed;
    for (let i = shuffled.length - 1; i > 0; i--) {
      s = (Math.imul(s, 1664525) + 1013904223) >>> 0;
      const j = s % (i + 1);
      [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
    }
    const correctIndex = shuffled.indexOf(answer);
    return {
      id,
      level,
      promotion,
      topic,
      imageKey,
      imageUrl: QUIZ_IMAGES[imageKey],
      question,
      options: shuffled as [string, string, string, string],
      correctIndex,
      fact,
    };
  });
}
