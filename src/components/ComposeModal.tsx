import React from 'react';
import { X } from 'lucide-react';
import { PostComposer } from './PostComposer';
import type { Community, PublicProfile } from '../types/wrestling';

interface ComposeModalProps {
  open: boolean;
  initialClipMode?: boolean;
  profile: PublicProfile | null;
  communities?: Community[];
  defaultCommunityId?: string;
  onClose: () => void;
  onRequireAuth: () => void;
}

export function ComposeModal({
  open,
  initialClipMode = false,
  profile,
  communities = [],
  defaultCommunityId = '',
  onClose,
  onRequireAuth,
}: ComposeModalProps) {
  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-xl rounded-t-2xl sm:rounded-2xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-[#12141A] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-5 py-3.5 border-b border-zinc-200 dark:border-zinc-800">
          <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
            {initialClipMode ? 'تنزيل لقطة مصارعة جديدة' : 'نشر خبر أو لقطة مصارعة'}
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="min-w-[40px] min-h-[40px] rounded-lg hover:bg-zinc-100 dark:hover:bg-zinc-800 flex items-center justify-center text-zinc-500 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <PostComposer
          profile={profile}
          communities={communities}
          defaultCommunityId={defaultCommunityId}
          onRequireAuth={onRequireAuth}
          onPostCreated={onClose}
          compact
          initialClipMode={initialClipMode}
        />
      </div>
    </div>
  );
}
