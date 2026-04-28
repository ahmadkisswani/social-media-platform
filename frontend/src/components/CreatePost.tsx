import { useState } from 'react';
import { User } from '../types';

interface CreatePostProps {
  onSubmit: (content: string, image?: File) => void;
  isLoading: boolean;
}

export default function CreatePost({ onSubmit, isLoading }: CreatePostProps) {
  const [content, setContent] = useState('');
  const [image, setImage] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  
  const handleImageChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      setImage(file);
      setPreviewUrl(URL.createObjectURL(file));
    }
  };
  
  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    
    onSubmit(content, image || undefined);
    setContent('');
    setImage(null);
    setPreviewUrl(null);
  };
  
  return (
    <div className="card mb-4">
      <form onSubmit={handleSubmit}>
        <textarea
          className="input-field mb-3 min-h-[100px] resize-none"
          placeholder="What's on your mind?"
          value={content}
          onChange={(e) => setContent(e.target.value)}
          required
        />
        
        {previewUrl && (
          <div className="mb-3 relative">
            <img src={previewUrl} alt="Preview" className="max-h-64 rounded-lg" />
            <button
              type="button"
              onClick={() => {
                setImage(null);
                setPreviewUrl(null);
              }}
              className="absolute top-2 right-2 bg-red-500 text-white rounded-full w-6 h-6"
            >
              ×
            </button>
          </div>
        )}
        
        <div className="flex items-center justify-between">
          <label className="cursor-pointer text-blue-600 hover:text-blue-700">
            📷 Add Photo
            <input
              type="file"
              accept="image/*"
              onChange={handleImageChange}
              className="hidden"
            />
          </label>
          
          <button
            type="submit"
            className="btn-primary"
            disabled={isLoading || !content.trim()}
          >
            {isLoading ? 'Posting...' : 'Post'}
          </button>
        </div>
      </form>
    </div>
  );
}
