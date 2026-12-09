import React, { useState } from 'react';
import { Film, Volume2, VolumeX } from 'lucide-react';
import type { ClipType } from '../types/wrestling';

interface MediaPlayerProps {
  clipUrl: string;
  clipType: ClipType;
  posterUrl?: string;
  title?: string;
  compact?: boolean;
}

export function MediaPlayer({
  clipUrl,
  clipType,
  posterUrl,
  title = 'لقطة مصارعة',
  compact = false,
}: MediaPlayerProps) {
  const [imgError, setImgError] = useState(false);
  const [videoError, setVideoError] = useState(false);
  const [muted, setMuted] = useState(true);

  if (!clipUrl || clipType === 'none') return null;

  if (clipType === 'youtube') {
    return (
      <div className="mt-3 overflow-hidden rounded-xl border border-zinc-200 dark:border-zinc-800 bg-black aspect-video">
        <iframe
          src={clipUrl}
          title={title}
          className="w-full h-full"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
          allowFullScreen
          loading="lazy"
        />
      </div>
    );
  }

  if (clipType === 'image') {
    if (imgError) {
      return (
        <div className="mt-3 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-gradient-to-br from-zinc-900 to-zinc-800 p-6 flex flex-col items-center justify-center gap-2 text-zinc-400 aspect-video">
          <Film className="w-8 h-8 text-red-500" />
          <span className="text-xs font-medium">{title}</span>
        </div>
      );
    }

    return (
      <div className="mt-3 overflow-hidden rounded-xl border border-zinc-200 dark:border-zinc-800 bg-zinc-950">
        <img
          src={clipUrl}
          alt={title}
          referrerPolicy="no-referrer"
          onError={() => setImgError(true)}
          className={`w-full object-cover ${compact ? 'max-h-72' : 'max-h-[440px]'}`}
          loading="lazy"
        />
      </div>
    );
  }

  // Uploaded or direct MP4/WebM video clip
  if (videoError) {
    return (
      <div className="mt-3 rounded-xl border border-zinc-200 dark:border-zinc-800 bg-gradient-to-br from-zinc-900 to-zinc-800 p-6 flex flex-col items-center justify-center gap-2 text-zinc-400 aspect-video">
        <Film className="w-8 h-8 text-red-500" />
        <span className="text-xs font-medium">تعذر تشغيل مقطع الفيديو</span>
      </div>
    );
  }

  return (
    <div className="mt-3 relative overflow-hidden rounded-xl border border-zinc-200 dark:border-zinc-800 bg-black group">
      <video
        src={clipUrl}
        poster={posterUrl || undefined}
        controls
        playsInline
        muted={muted}
        preload="metadata"
        onError={() => setVideoError(true)}
        className={`w-full bg-black object-contain ${compact ? 'max-h-80' : 'max-h-[480px]'}`}
      />
      <button
        type="button"
        onClick={(e) => {
          e.stopPropagation();
          setMuted((prev) => !prev);
        }}
        aria-label={muted ? 'تشغيل الصوت' : 'كتم الصوت'}
        className="absolute top-3 left-3 min-w-[40px] min-h-[40px] rounded-lg bg-black/70 hover:bg-black/90 text-white flex items-center justify-center transition-colors cursor-pointer"
      >
        {muted ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
      </button>
    </div>
  );
}
