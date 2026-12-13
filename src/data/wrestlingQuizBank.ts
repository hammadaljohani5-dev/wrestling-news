import { QUIZ_IMAGES, QUIZ_LEVELS, type QuizLevelId, type QuizLevelInfo, type QuizQuestion } from './quizTypes';
import { QUIZ_LEVEL_1 } from './quizLevel1';
import { QUIZ_LEVEL_2 } from './quizLevel2';
import { QUIZ_LEVEL_3 } from './quizLevel3';
import { QUIZ_LEVEL_4 } from './quizLevel4';

export { QUIZ_IMAGES, QUIZ_LEVELS };
export type { QuizLevelId, QuizLevelInfo, QuizQuestion };

const LEVEL_BANKS: Record<QuizLevelId, QuizQuestion[]> = {
  1: QUIZ_LEVEL_1,
  2: QUIZ_LEVEL_2,
  3: QUIZ_LEVEL_3,
  4: QUIZ_LEVEL_4,
};

export function getQuestionsForLevel(level: QuizLevelId): QuizQuestion[] {
  return LEVEL_BANKS[level] || QUIZ_LEVEL_1;
}

export function getAllQuizQuestions(): QuizQuestion[] {
  return [
    ...QUIZ_LEVEL_1,
    ...QUIZ_LEVEL_2,
    ...QUIZ_LEVEL_3,
    ...QUIZ_LEVEL_4,
  ];
}

export function getLevelQuestionCount(level: QuizLevelId): number {
  return getQuestionsForLevel(level).length;
}

/**
 * Draws up to `count` questions from `level` that do NOT exist in `seenIds`.
 * Uses Fisher-Yates shuffle so every round delivers fresh unseen questions without repetition.
 */
export function drawUnseenRoundQuestions(
  level: QuizLevelId,
  seenIds: Iterable<string>,
  count = 10
): QuizQuestion[] {
  const seen = new Set(seenIds);
  const unseen = getQuestionsForLevel(level).filter((q) => !seen.has(q.id));
  const pool = [...unseen];
  for (let i = pool.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool.slice(0, Math.min(count, pool.length));
}
