import { useRef, useState } from 'react';
import { ListingPhoto } from '../../types';

/**
 * Swipeable photo gallery: scroll-snap does the swiping on phones, arrows and dots work on
 * computers. No library needed.
 */
export default function Gallery({ photos, alt }: { photos: ListingPhoto[]; alt: string }) {
  const track = useRef<HTMLDivElement>(null);
  const [index, setIndex] = useState(0);

  if (photos.length === 0) {
    return (
      <div className="aspect-[4/3] rounded-xl bg-gray-200 dark:bg-gray-700 flex items-center justify-center text-gray-500">
        No photos yet
      </div>
    );
  }

  const goTo = (next: number) => {
    const el = track.current;
    if (!el) return;
    const clamped = Math.max(0, Math.min(photos.length - 1, next));
    el.scrollTo({ left: clamped * el.clientWidth, behavior: 'smooth' });
  };

  return (
    <div className="relative">
      <div
        ref={track}
        className="flex overflow-x-auto snap-x snap-mandatory rounded-xl [scrollbar-width:none]"
        onScroll={(e) => setIndex(Math.round(e.currentTarget.scrollLeft / e.currentTarget.clientWidth))}
        aria-label={`${alt} photos`}
      >
        {photos.map((photo, i) => (
          <img
            key={photo.id}
            src={photo.url}
            alt={`${alt}, photo ${i + 1} of ${photos.length}`}
            className="w-full flex-none snap-center aspect-[4/3] object-cover bg-gray-200"
            loading={i === 0 ? 'eager' : 'lazy'}
          />
        ))}
      </div>
      {photos.length > 1 && (
        <>
          <button
            type="button"
            onClick={() => goTo(index - 1)}
            disabled={index === 0}
            aria-label="Previous photo"
            className="hidden sm:flex absolute left-2 top-1/2 -translate-y-1/2 w-9 h-9 items-center justify-center rounded-full bg-white/90 text-gray-900 shadow disabled:opacity-0"
          >
            ‹
          </button>
          <button
            type="button"
            onClick={() => goTo(index + 1)}
            disabled={index === photos.length - 1}
            aria-label="Next photo"
            className="hidden sm:flex absolute right-2 top-1/2 -translate-y-1/2 w-9 h-9 items-center justify-center rounded-full bg-white/90 text-gray-900 shadow disabled:opacity-0"
          >
            ›
          </button>
          <div className="absolute bottom-2 inset-x-0 flex justify-center gap-1.5">
            {photos.map((photo, i) => (
              <button
                key={photo.id}
                type="button"
                onClick={() => goTo(i)}
                aria-label={`Show photo ${i + 1}`}
                className={`h-2 rounded-full transition-all ${i === index ? 'w-5 bg-white' : 'w-2 bg-white/60'}`}
              />
            ))}
          </div>
          <span className="absolute top-2 right-2 rounded-full bg-black/60 px-2 py-0.5 text-xs text-white">
            {index + 1} / {photos.length}
          </span>
        </>
      )}
    </div>
  );
}
