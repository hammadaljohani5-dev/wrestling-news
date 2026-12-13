import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  Award,
  CheckCircle2,
  Flame,
  Gamepad2,
  Play,
  RotateCcw,
  Sparkles,
  Trophy,
  Volume2,
  VolumeX,
  XCircle,
} from 'lucide-react';
import {
  QUIZ_IMAGES,
  QUIZ_LEVELS,
  drawUnseenRoundQuestions,
  getQuestionsForLevel,
  type QuizLevelId,
  type QuizQuestion,
} from '../data/wrestlingQuizBank';

type GameScreen = 'TITLE_MENU' | 'PLAYING' | 'ROUND_SUMMARY';

interface LevelProgress {
  seenIds: string[];
  bestScore: number;
  bestStreak: number;
  totalAnswered: number;
  totalCorrect: number;
}

type QuizStorageMap = Record<QuizLevelId, LevelProgress>;

const STORAGE_KEY = 'wn_quiz_progress_v1';
const MUTE_STORAGE_KEY = 'wn_quiz_muted_v1';
const ROUND_SIZE = 10;
const ARABIC_OPTION_LETTERS = ['أ', 'ب', 'ج', 'د'];

function createDefaultProgress(): QuizStorageMap {
  return {
    1: { seenIds: [], bestScore: 0, bestStreak: 0, totalAnswered: 0, totalCorrect: 0 },
    2: { seenIds: [], bestScore: 0, bestStreak: 0, totalAnswered: 0, totalCorrect: 0 },
    3: { seenIds: [], bestScore: 0, bestStreak: 0, totalAnswered: 0, totalCorrect: 0 },
    4: { seenIds: [], bestScore: 0, bestStreak: 0, totalAnswered: 0, totalCorrect: 0 },
  };
}

function loadQuizProgress(): QuizStorageMap {
  const base = createDefaultProgress();
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return base;
    const parsed = JSON.parse(raw) as Partial<Record<string, Partial<LevelProgress>>>;
    ([1, 2, 3, 4] as QuizLevelId[]).forEach((lvl) => {
      const entry = parsed[String(lvl)];
      if (!entry) return;
      const validIds = new Set(getQuestionsForLevel(lvl).map((q) => q.id));
      const cleanSeen = Array.isArray(entry.seenIds)
        ? Array.from(new Set(entry.seenIds.filter((id) => typeof id === 'string' && validIds.has(id))))
        : [];
      base[lvl] = {
        seenIds: cleanSeen,
        bestScore: Number(entry.bestScore) || 0,
        bestStreak: Number(entry.bestStreak) || 0,
        totalAnswered: Number(entry.totalAnswered) || 0,
        totalCorrect: Number(entry.totalCorrect) || 0,
      };
    });
    return base;
  } catch {
    return base;
  }
}

function saveQuizProgress(map: QuizStorageMap) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(map));
  } catch {
    // Ignore storage quota errors
  }
}

export function WrestlingQuizGame() {
  const [progress, setProgress] = useState<QuizStorageMap>(() => loadQuizProgress());
  const [muted, setMuted] = useState<boolean>(() => localStorage.getItem(MUTE_STORAGE_KEY) === 'true');
  const [screen, setScreen] = useState<GameScreen>('TITLE_MENU');
  const [activeLevel, setActiveLevel] = useState<QuizLevelId>(1);
  const [roundQuestions, setRoundQuestions] = useState<QuizQuestion[]>([]);
  const [questionIndex, setQuestionIndex] = useState(0);
  const [selectedOption, setSelectedOption] = useState<number | null>(null);
  const [roundScore, setRoundScore] = useState(0);
  const [roundCorrect, setRoundCorrect] = useState(0);
  const [streak, setStreak] = useState(0);
  const [maxRoundStreak, setMaxRoundStreak] = useState(0);
  const [brokenImages, setBrokenImages] = useState<Set<string>>(new Set());

  const audioCtxRef = useRef<AudioContext | null>(null);

  useEffect(() => {
    saveQuizProgress(progress);
  }, [progress]);

  useEffect(() => {
    localStorage.setItem(MUTE_STORAGE_KEY, muted ? 'true' : 'false');
  }, [muted]);

  const playTone = (type: 'correct' | 'wrong' | 'finish') => {
    if (muted) return;
    try {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return;
      if (!audioCtxRef.current) {
        audioCtxRef.current = new AudioCtx();
      }
      const ctx = audioCtxRef.current;
      if (ctx.state === 'suspended') {
        void ctx.resume();
      }
      const now = ctx.currentTime;

      if (type === 'correct') {
        [523.25, 659.25].forEach((freq, i) => {
          const osc = ctx.createOscillator();
          const gain = ctx.createGain();
          osc.type = 'triangle';
          osc.frequency.setValueAtTime(freq, now + i * 0.08);
          gain.gain.setValueAtTime(0.08, now + i * 0.08);
          gain.gain.exponentialRampToValueAtTime(0.001, now + i * 0.08 + 0.16);
          osc.connect(gain);
          gain.connect(ctx.destination);
          osc.start(now + i * 0.08);
          osc.stop(now + i * 0.08 + 0.18);
        });
      } else if (type === 'wrong') {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sawtooth';
        osc.frequency.setValueAtTime(210, now);
        osc.frequency.exponentialRampToValueAtTime(145, now + 0.18);
        gain.gain.setValueAtTime(0.07, now);
        gain.gain.exponentialRampToValueAtTime(0.001, now + 0.2);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now);
        osc.stop(now + 0.22);
      } else {
        [523.25, 659.25, 783.99, 1046.5].forEach((freq, i) => {
          const osc = ctx.createOscillator();
          const gain = ctx.createGain();
          osc.type = 'triangle';
          osc.frequency.setValueAtTime(freq, now + i * 0.09);
          gain.gain.setValueAtTime(0.08, now + i * 0.09);
          gain.gain.exponentialRampToValueAtTime(0.001, now + i * 0.09 + 0.24);
          osc.connect(gain);
          gain.connect(ctx.destination);
          osc.start(now + i * 0.09);
          osc.stop(now + i * 0.09 + 0.26);
        });
      }
    } catch {
      // Ignore Web Audio restriction errors
    }
  };

  const totalStats = useMemo(() => {
    let totalQuestions = 0;
    let totalSeen = 0;
    let totalCorrect = 0;
    QUIZ_LEVELS.forEach((lvl) => {
      totalQuestions += getQuestionsForLevel(lvl.id).length;
      totalSeen += progress[lvl.id].seenIds.length;
      totalCorrect += progress[lvl.id].totalCorrect;
    });
    return { totalQuestions, totalSeen, totalCorrect };
  }, [progress]);

  const startRound = (levelId: QuizLevelId, forceReset = false) => {
    const currentSeen = forceReset ? [] : progress[levelId].seenIds;
    if (forceReset) {
      setProgress((prev) => ({
        ...prev,
        [levelId]: {
          ...prev[levelId],
          seenIds: [],
        },
      }));
    }
    const drawn = drawUnseenRoundQuestions(levelId, currentSeen, ROUND_SIZE);
    if (drawn.length === 0) {
      return;
    }
    setActiveLevel(levelId);
    setRoundQuestions(drawn);
    setQuestionIndex(0);
    setSelectedOption(null);
    setRoundScore(0);
    setRoundCorrect(0);
    setStreak(0);
    setMaxRoundStreak(0);
    setScreen('PLAYING');
  };

  const handleResetLevel = (levelId: QuizLevelId) => {
    setProgress((prev) => ({
      ...prev,
      [levelId]: {
        ...prev[levelId],
        seenIds: [],
      },
    }));
  };

  const currentQuestion = roundQuestions[questionIndex] || null;
  const activeLevelInfo = QUIZ_LEVELS.find((l) => l.id === activeLevel) || QUIZ_LEVELS[0];

  const handleSelectOption = (optionIdx: number) => {
    if (!currentQuestion || selectedOption !== null) return;
    setSelectedOption(optionIdx);

    const isCorrect = optionIdx === currentQuestion.correctIndex;
    const nextStreak = isCorrect ? streak + 1 : 0;
    const bonus = isCorrect ? Math.min(nextStreak * 5, 25) : 0;
    const pointsEarned = isCorrect ? 100 + bonus : 0;
    const nextScore = roundScore + pointsEarned;
    const nextCorrectCount = isCorrect ? roundCorrect + 1 : roundCorrect;
    const nextMaxStreak = Math.max(maxRoundStreak, nextStreak);

    setStreak(nextStreak);
    setMaxRoundStreak(nextMaxStreak);
    setRoundScore(nextScore);
    setRoundCorrect(nextCorrectCount);
    playTone(isCorrect ? 'correct' : 'wrong');

    setProgress((prev) => {
      const current = prev[activeLevel];
      const nextSeen = current.seenIds.includes(currentQuestion.id)
        ? current.seenIds
        : [...current.seenIds, currentQuestion.id];
      return {
        ...prev,
        [activeLevel]: {
          seenIds: nextSeen,
          bestScore: Math.max(current.bestScore, nextScore),
          bestStreak: Math.max(current.bestStreak, nextStreak),
          totalAnswered: current.totalAnswered + 1,
          totalCorrect: current.totalCorrect + (isCorrect ? 1 : 0),
        },
      };
    });
  };

  const handleNextQuestion = () => {
    if (questionIndex + 1 < roundQuestions.length) {
      setQuestionIndex((prev) => prev + 1);
      setSelectedOption(null);
    } else {
      playTone('finish');
      setScreen('ROUND_SUMMARY');
    }
  };

  const markImageBroken = (src: string) => {
    setBrokenImages((prev) => {
      const next = new Set(prev);
      next.add(src);
      return next;
    });
  };

  // ---------------- SCREEN 1: TITLE_MENU ----------------
  if (screen === 'TITLE_MENU') {
    return (
      <div className="p-4 sm:p-5 space-y-5">
        {/* Compact Game Header */}
        <div className="flex items-center justify-between gap-3 pb-3 border-b border-zinc-200 dark:border-zinc-800/80">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-[var(--app-accent-soft)] border border-[var(--app-accent-border)] text-[var(--app-accent-ink)] flex items-center justify-center shrink-0">
              <Gamepad2 className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h2 className="text-base sm:text-lg font-extrabold text-zinc-900 dark:text-white truncate">
                تحدي أخبار المصارعة
              </h2>
              <p className="text-xs text-zinc-500 dark:text-zinc-400 font-mono-tabular">
                4 مستويات · {totalStats.totalQuestions.toLocaleString('en-US')} سؤال بصور حصرية بدون تكرار
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setMuted((m) => !m)}
            aria-label={muted ? 'تشغيل الصوت' : 'كتم الصوت'}
            title={muted ? 'تشغيل الصوت' : 'كتم الصوت'}
            className="min-w-[40px] min-h-[40px] rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] flex items-center justify-center text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer shrink-0"
          >
            {muted ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
          </button>
        </div>

        {/* Overall Progress Strip */}
        <div className="app-card-shape border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] p-4 flex flex-wrap items-center justify-between gap-3">
          <div className="space-y-0.5">
            <p className="text-xs font-bold text-zinc-500 dark:text-zinc-400">
              رصيدك الكلي في بنك الأسئلة
            </p>
            <p className="text-sm sm:text-base font-extrabold text-zinc-900 dark:text-zinc-100 font-mono-tabular">
              تم حل {totalStats.totalSeen} من أصل {totalStats.totalQuestions} سؤال · إجابات صحيحة: {totalStats.totalCorrect}
            </p>
          </div>
          <span className="text-xs font-bold text-[var(--app-accent-ink)]">
            نظام منع التكرار مُفعّل تلقائياً
          </span>
        </div>

        {/* 4 Level Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {QUIZ_LEVELS.map((lvl) => {
            const totalInLevel = getQuestionsForLevel(lvl.id).length;
            const lvlProg = progress[lvl.id];
            const seenCount = lvlProg.seenIds.length;
            const remaining = Math.max(0, totalInLevel - seenCount);
            const pct = totalInLevel > 0 ? Math.min(100, Math.round((seenCount / totalInLevel) * 100)) : 0;
            const heroSrc = lvl.imageUrl;
            const isBroken = brokenImages.has(heroSrc);

            return (
              <div
                key={lvl.id}
                className="app-card-shape overflow-hidden border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] flex flex-col justify-between"
              >
                <div>
                  {/* 16:9 Image Header */}
                  <div className="relative aspect-video bg-zinc-900 overflow-hidden">
                    {!isBroken ? (
                      <img
                        src={heroSrc}
                        alt={lvl.title}
                        referrerPolicy="no-referrer"
                        onError={() => markImageBroken(heroSrc)}
                        className="w-full h-full object-cover"
                      />
                    ) : (
                      <div className="w-full h-full bg-gradient-to-br from-zinc-900 via-zinc-800 to-black flex items-center justify-center">
                        <Trophy className="w-10 h-10 text-zinc-500" />
                      </div>
                    )}
                    <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/35 to-transparent" />
                    <div className="absolute bottom-3 right-3 left-3 flex items-end justify-between gap-2">
                      <div>
                        <p className="text-[11px] font-bold text-amber-400">
                          {lvl.subtitle}
                        </p>
                        <h3 className="text-base font-extrabold text-white">
                          {lvl.title}
                        </h3>
                      </div>
                      <span className="text-xs font-extrabold text-white font-mono-tabular">
                        {totalInLevel} سؤال
                      </span>
                    </div>
                  </div>

                  {/* Body */}
                  <div className="p-4 space-y-3">
                    <p className="text-xs leading-relaxed text-zinc-600 dark:text-zinc-400">
                      {lvl.description}
                    </p>

                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between text-[11px] font-mono-tabular">
                        <span className="font-bold text-zinc-700 dark:text-zinc-300">
                          متبقي {remaining} سؤال جديد
                        </span>
                        <span className="text-zinc-500">
                          {seenCount} / {totalInLevel} ({pct}%)
                        </span>
                      </div>
                      <div className="h-2 rounded-full bg-zinc-100 dark:bg-zinc-800 overflow-hidden">
                        <div
                          className="h-full bg-[var(--app-accent)] transition-all"
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                    </div>

                    <div className="flex items-center justify-between text-[11px] text-zinc-500 font-mono-tabular pt-0.5">
                      <span>أعلى نقاط: {lvlProg.bestScore}</span>
                      <span>أطول سلسلة: {lvlProg.bestStreak}</span>
                    </div>
                  </div>
                </div>

                {/* Actions */}
                <div className="px-4 pb-4 flex items-center gap-2">
                  {remaining > 0 ? (
                    <button
                      type="button"
                      onClick={() => startRound(lvl.id, false)}
                      className="flex-1 min-h-[44px] px-4 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-extrabold flex items-center justify-center gap-2 transition-colors cursor-pointer"
                    >
                      <Play className="w-4 h-4 fill-current" />
                      <span>
                        {remaining >= ROUND_SIZE
                          ? `ابدأ جولة (${ROUND_SIZE} أسئلة)`
                          : `أكمل آخر ${remaining} أسئلة`}
                      </span>
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => startRound(lvl.id, true)}
                      className="flex-1 min-h-[44px] px-4 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-xs font-extrabold flex items-center justify-center gap-2 transition-colors cursor-pointer"
                    >
                      <RotateCcw className="w-4 h-4" />
                      <span>أعد الأسئلة وابدأ من جديد</span>
                    </button>
                  )}

                  {seenCount > 0 && remaining > 0 && (
                    <button
                      type="button"
                      onClick={() => handleResetLevel(lvl.id)}
                      title="تصفير سجل الأسئلة المحلولة"
                      aria-label="تصفير سجل الأسئلة المحلولة"
                      className="min-w-[44px] min-h-[44px] rounded-xl border border-zinc-200 dark:border-zinc-800 hover:bg-zinc-100 dark:hover:bg-zinc-800 text-zinc-500 flex items-center justify-center cursor-pointer"
                    >
                      <RotateCcw className="w-4 h-4" />
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  // ---------------- SCREEN 2: PLAYING ----------------
  if (screen === 'PLAYING' && currentQuestion) {
    const qImgSrc = QUIZ_IMAGES[currentQuestion.imageKey];
    const isBroken = brokenImages.has(qImgSrc);
    const totalInRound = roundQuestions.length;
    const isAnswered = selectedOption !== null;
    const levelTotal = getQuestionsForLevel(activeLevel).length;
    const levelRemaining = Math.max(0, levelTotal - progress[activeLevel].seenIds.length);
    const roundPct = Math.round(((questionIndex + (isAnswered ? 1 : 0)) / totalInRound) * 100);

    return (
      <div className="p-4 sm:p-5 space-y-4">
        {/* Compact In-Game HUD */}
        <div className="flex items-center justify-between gap-2 pb-2.5 border-b border-zinc-200 dark:border-zinc-800/80">
          <button
            type="button"
            onClick={() => setScreen('TITLE_MENU')}
            className="inline-flex items-center gap-1.5 min-h-[38px] px-2.5 rounded-lg text-xs font-bold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            <ArrowRight className="w-4 h-4" />
            <span>المستويات</span>
          </button>

          <div className="flex items-center gap-3 text-xs font-extrabold font-mono-tabular">
            <span className="text-zinc-700 dark:text-zinc-200">
              {questionIndex + 1} / {totalInRound}
            </span>
            <span className="text-[var(--app-accent-ink)]">
              {roundScore} نقطة
            </span>
            {streak > 0 && (
              <span className="inline-flex items-center gap-0.5 text-amber-500">
                <Flame className="w-3.5 h-3.5" />
                {streak}x
              </span>
            )}
          </div>

          <button
            type="button"
            onClick={() => setMuted((m) => !m)}
            aria-label={muted ? 'تشغيل الصوت' : 'كتم الصوت'}
            className="min-w-[38px] min-h-[38px] rounded-lg flex items-center justify-center text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800 cursor-pointer"
          >
            {muted ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
          </button>
        </div>

        {/* Thin Progress Line */}
        <div className="space-y-1">
          <div className="flex items-center justify-between text-[11px] text-zinc-500 font-mono-tabular">
            <span>
              {activeLevelInfo.title}
            </span>
            <span>متبقي بالمستوى: {levelRemaining} سؤال جديد</span>
          </div>
          <div className="h-1.5 rounded-full bg-zinc-100 dark:bg-zinc-800 overflow-hidden">
            <div
              className="h-full bg-[var(--app-accent)] transition-all duration-300"
              style={{ width: `${roundPct}%` }}
            />
          </div>
        </div>

        {/* Question Card with 16:9 Image Header */}
        <div className="app-card-shape overflow-hidden border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A]">
          <div className="relative aspect-video bg-zinc-900 overflow-hidden">
            {!isBroken ? (
              <img
                src={qImgSrc}
                alt={currentQuestion.topic}
                referrerPolicy="no-referrer"
                onError={() => markImageBroken(qImgSrc)}
                className="w-full h-full object-cover"
              />
            ) : (
              <div className="w-full h-full bg-gradient-to-br from-zinc-900 via-zinc-800 to-black flex flex-col items-center justify-center gap-1">
                <Trophy className="w-10 h-10 text-zinc-500" />
                <span className="text-xs font-bold text-zinc-400">{currentQuestion.promotion}</span>
              </div>
            )}
            <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/25 to-transparent" />
            <div className="absolute bottom-3 right-3.5 left-3.5 flex items-center justify-between gap-2 text-xs font-bold text-white/95">
              <span>
                {currentQuestion.promotion} · {currentQuestion.topic}
              </span>
              <span className="font-mono-tabular text-amber-300">
                سؤال #{questionIndex + 1}
              </span>
            </div>
          </div>

          <div className="p-4 sm:p-5 space-y-4">
            <h3 className="text-base sm:text-lg font-extrabold leading-relaxed text-zinc-900 dark:text-white">
              {currentQuestion.question}
            </h3>

            {/* 4 Answer Options */}
            <div className="space-y-2.5">
              {currentQuestion.options.map((option, idx) => {
                const isThisSelected = selectedOption === idx;
                const isThisCorrect = idx === currentQuestion.correctIndex;

                let btnClass =
                  'border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/70 hover:bg-zinc-100 dark:hover:bg-zinc-800/90 text-zinc-900 dark:text-zinc-100';
                let badgeClass =
                  'bg-zinc-200 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-300';

                if (isAnswered) {
                  if (isThisCorrect) {
                    btnClass =
                      'border-emerald-500 bg-emerald-500/15 text-emerald-700 dark:text-emerald-300';
                    badgeClass = 'bg-emerald-500 text-white';
                  } else if (isThisSelected) {
                    btnClass =
                      'border-red-500 bg-red-500/15 text-red-700 dark:text-red-300';
                    badgeClass = 'bg-red-500 text-white';
                  } else {
                    btnClass =
                      'border-zinc-200/60 dark:border-zinc-800/60 bg-zinc-50/40 dark:bg-zinc-900/30 text-zinc-400 dark:text-zinc-500';
                    badgeClass = 'bg-zinc-200/60 dark:bg-zinc-800/60 text-zinc-400';
                  }
                }

                return (
                  <button
                    key={idx}
                    type="button"
                    disabled={isAnswered}
                    onClick={() => handleSelectOption(idx)}
                    className={`w-full min-h-[48px] px-3.5 py-2.5 rounded-xl border text-right flex items-center justify-between gap-3 transition-colors ${
                      isAnswered ? 'cursor-default' : 'cursor-pointer'
                    } ${btnClass}`}
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <span
                        className={`w-7 h-7 rounded-lg text-xs font-extrabold flex items-center justify-center shrink-0 ${badgeClass}`}
                      >
                        {ARABIC_OPTION_LETTERS[idx]}
                      </span>
                      <span className="text-sm font-bold leading-snug break-words">
                        {option}
                      </span>
                    </div>

                    {isAnswered && isThisCorrect && (
                      <CheckCircle2 className="w-5 h-5 text-emerald-500 shrink-0" />
                    )}
                    {isAnswered && isThisSelected && !isThisCorrect && (
                      <XCircle className="w-5 h-5 text-red-500 shrink-0" />
                    )}
                  </button>
                );
              })}
            </div>

            {/* Instant Explanation + Next CTA */}
            {isAnswered && (
              <div className="pt-2 space-y-3 border-t border-zinc-200 dark:border-zinc-800">
                <div className="rounded-xl bg-zinc-100 dark:bg-zinc-900 p-3.5 space-y-1">
                  <p className="text-xs font-extrabold text-[var(--app-accent-ink)]">
                    {selectedOption === currentQuestion.correctIndex
                      ? 'إجابة صحيحة! معلومة إضافية:'
                      : `الإجابة الصحيحة: ${currentQuestion.options[currentQuestion.correctIndex]}`}
                  </p>
                  <p className="text-xs leading-relaxed text-zinc-700 dark:text-zinc-300">
                    {currentQuestion.fact}
                  </p>
                </div>

                <button
                  type="button"
                  onClick={handleNextQuestion}
                  className="w-full min-h-[46px] px-5 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-sm font-extrabold flex items-center justify-center gap-2 transition-colors cursor-pointer"
                >
                  <span>
                    {questionIndex + 1 < totalInRound ? 'السؤال التالي' : 'عرض نتيجة الجولة'}
                  </span>
                  <Sparkles className="w-4 h-4" />
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  // ---------------- SCREEN 3: ROUND_SUMMARY ----------------
  const totalInRound = roundQuestions.length || 1;
  const accuracy = Math.round((roundCorrect / totalInRound) * 100);
  const levelTotal = getQuestionsForLevel(activeLevel).length;
  const levelSeen = progress[activeLevel].seenIds.length;
  const levelRemaining = Math.max(0, levelTotal - levelSeen);

  const rankTitle =
    accuracy >= 90
      ? 'أسطورة الحدث الرئيسي'
      : accuracy >= 70
        ? 'بطل العرض'
        : accuracy >= 50
          ? 'نجم الحلبة الصاعد'
          : 'متحدي جديد';

  return (
    <div className="p-4 sm:p-6">
      <div className="app-card-shape overflow-hidden border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A]">
        <div className="relative aspect-video bg-zinc-900 overflow-hidden">
          <img
            src={activeLevelInfo.imageUrl}
            alt={activeLevelInfo.title}
            referrerPolicy="no-referrer"
            className="w-full h-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/45 to-black/20 flex flex-col items-center justify-center text-center p-4">
            <Award className="w-12 h-12 text-amber-400 mb-2" />
            <p className="text-xs font-bold text-amber-300">
              {activeLevelInfo.title}
            </p>
            <h2 className="text-2xl font-extrabold text-white mt-0.5">{rankTitle}</h2>
          </div>
        </div>

        <div className="p-5 space-y-5">
          <div className="grid grid-cols-3 gap-3 text-center">
            <div className="rounded-xl bg-zinc-100 dark:bg-zinc-900 p-3">
              <p className="text-[11px] text-zinc-500">النقاط</p>
              <p className="text-lg font-extrabold text-[var(--app-accent-ink)] font-mono-tabular">
                {roundScore}
              </p>
            </div>
            <div className="rounded-xl bg-zinc-100 dark:bg-zinc-900 p-3">
              <p className="text-[11px] text-zinc-500">الإجابات الصحيحة</p>
              <p className="text-lg font-extrabold text-emerald-500 font-mono-tabular">
                {roundCorrect} / {totalInRound}
              </p>
            </div>
            <div className="rounded-xl bg-zinc-100 dark:bg-zinc-900 p-3">
              <p className="text-[11px] text-zinc-500">أطول سلسلة</p>
              <p className="text-lg font-extrabold text-amber-500 font-mono-tabular">
                {maxRoundStreak}x
              </p>
            </div>
          </div>

          <div className="rounded-xl border border-zinc-200 dark:border-zinc-800 p-3.5 flex items-center justify-between text-xs font-mono-tabular">
            <span className="text-zinc-600 dark:text-zinc-400">
              الأسئلة المتبقية بدون تكرار في هذا المستوى
            </span>
            <span className="font-extrabold text-zinc-900 dark:text-white">
              {levelRemaining} / {levelTotal}
            </span>
          </div>

          <div className="flex flex-col sm:flex-row gap-2.5">
            {levelRemaining > 0 ? (
              <button
                type="button"
                onClick={() => startRound(activeLevel, false)}
                className="flex-1 min-h-[46px] px-4 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-sm font-extrabold flex items-center justify-center gap-2 cursor-pointer"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>جولة جديدة بدون تكرار</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => startRound(activeLevel, true)}
                className="flex-1 min-h-[46px] px-4 app-btn-shape border border-[var(--app-accent-border)] bg-[var(--app-accent)] hover:bg-[var(--app-accent-hover)] text-[var(--app-accent-on)] text-sm font-extrabold flex items-center justify-center gap-2 cursor-pointer"
              >
                <RotateCcw className="w-4 h-4" />
                <span>أكملت المستوى! أعد الأسئلة</span>
              </button>
            )}

            <button
              type="button"
              onClick={() => setScreen('TITLE_MENU')}
              className="min-h-[46px] px-5 rounded-xl border border-zinc-300 dark:border-zinc-700 hover:bg-zinc-100 dark:hover:bg-zinc-800 text-sm font-bold text-zinc-700 dark:text-zinc-200 cursor-pointer"
            >
              العودة للمستويات
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
