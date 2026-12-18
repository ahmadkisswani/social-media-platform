import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { apiService } from '../../services/api';
import {
  CURRENCIES, Currency, ListingCategory, ListingKind, NewListing, PART_TYPES, PartCondition, PartType, RentPeriod,
} from '../../types';
import { capitalize } from '../../components/market/format';

const MAX_PHOTOS = 8;
const MAX_BYTES = 5 * 1024 * 1024;

/** Readable text for the API's stable error codes. */
const ERRORS: Record<string, string> = {
  'listing.make.required': 'Enter the make.',
  'listing.model.required': 'Enter the model.',
  'listing.year.invalid': 'Enter a real year.',
  'listing.title.required': 'Give the part a short title.',
  'listing.partType.required': 'Choose the kind of part.',
  'listing.condition.required': 'Is it new or used?',
  'listing.price.invalid': 'Enter a price above zero.',
  'listing.city.required': 'Enter your city.',
  'listing.phone.invalid': 'Phone numbers have 7 to 15 digits, with an optional + at the start.',
  'listing.whatsapp.needsPhone': 'Add a phone number to use WhatsApp.',
  'listing.rentPeriod.required': 'Say per day, week or month.',
  'listing.rent.carsOnly': 'Only cars can be rented.',
};

function errorText(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as { code?: string; errors?: { message: string }[] } | undefined;
    const code = data?.errors?.[0]?.message ?? data?.code;
    if (code && ERRORS[code]) return ERRORS[code];
  }
  return 'Something went wrong. Check the form and try again.';
}

export default function NewListingPage() {
  const navigate = useNavigate();
  const [category, setCategory] = useState<ListingCategory>('car');
  const [kind, setKind] = useState<ListingKind>('sale');
  const [rentPeriod, setRentPeriod] = useState<RentPeriod>('day');
  const [form, setForm] = useState({
    title: '', make: '', model: '', year: '', mileageKm: '', fitsMake: '', fitsModel: '',
    price: '', city: '', description: '', phone: '',
  });
  const [partType, setPartType] = useState<PartType>('wheels');
  const [condition, setCondition] = useState<PartCondition>('used');
  const [currency, setCurrency] = useState<Currency>('JOD');
  const [whatsapp, setWhatsapp] = useState(false);
  const [photos, setPhotos] = useState<File[]>([]);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
    setForm({ ...form, [key]: e.target.value });

  const addPhotos = (files: FileList | null) => {
    const picked = Array.from(files ?? []).filter((file) => file.size <= MAX_BYTES);
    setPhotos((current) => [...current, ...picked].slice(0, MAX_PHOTOS));
  };

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    const car = category === 'car';
    const listing: NewListing = {
      category,
      kind: car ? kind : 'sale',
      rentPeriod: car && kind === 'rent' ? rentPeriod : undefined,
      title: form.title || undefined,
      ...(car
        ? { make: form.make, model: form.model, year: Number(form.year), mileageKm: form.mileageKm ? Number(form.mileageKm) : undefined }
        : { partType, condition, fitsMake: form.fitsMake || undefined, fitsModel: form.fitsModel || undefined }),
      price: Number(form.price),
      currency,
      city: form.city,
      description: form.description || undefined,
      phone: form.phone || undefined,
      whatsapp: Boolean(form.phone) && whatsapp,
    };
    try {
      const created = await apiService.createListing(listing);
      // Photos go up one by one, in the order chosen; the first is the cover.
      for (const photo of photos) {
        await apiService.addListingPhoto(created.id, photo);
      }
      navigate(`/market/${created.id}`);
    } catch (err) {
      setError(errorText(err));
      setSaving(false);
    }
  };

  const choice = (active: boolean) =>
    `flex-1 rounded-lg border px-3 py-2 font-semibold ${
      active ? 'bg-blue-600 border-blue-600 text-white' : 'border-gray-300 dark:border-gray-600'
    }`;

  return (
    <form onSubmit={submit} className="max-w-2xl mx-auto card space-y-4">
      <h1 className="text-2xl font-bold">Sell or rent</h1>

      <div className="flex gap-2">
        <button type="button" className={choice(category === 'car')} onClick={() => setCategory('car')}>A car</button>
        <button type="button" className={choice(category === 'part')} onClick={() => setCategory('part')}>A part</button>
      </div>

      {category === 'car' && (
        <div className="flex gap-2">
          <button type="button" className={choice(kind === 'sale')} onClick={() => setKind('sale')}>For sale</button>
          <button type="button" className={choice(kind === 'rent')} onClick={() => setKind('rent')}>For rent</button>
        </div>
      )}

      {category === 'car' ? (
        <div className="grid grid-cols-2 gap-3">
          <input className="input-field" placeholder="Make" value={form.make} onChange={set('make')} required />
          <input className="input-field" placeholder="Model" value={form.model} onChange={set('model')} required />
          <input className="input-field" placeholder="Year" inputMode="numeric" value={form.year} onChange={set('year')} required />
          <input className="input-field" placeholder="Km (optional)" inputMode="numeric" value={form.mileageKm} onChange={set('mileageKm')} />
        </div>
      ) : (
        <div className="grid grid-cols-2 gap-3">
          <input className="input-field col-span-2" placeholder="What is it? (e.g. 18 inch BBS wheels)" value={form.title} onChange={set('title')} required maxLength={120} />
          <select className="input-field" value={partType} onChange={(e) => setPartType(e.target.value as PartType)} aria-label="Kind of part">
            {PART_TYPES.map((type) => <option key={type} value={type}>{capitalize(type)}</option>)}
          </select>
          <select className="input-field" value={condition} onChange={(e) => setCondition(e.target.value as PartCondition)} aria-label="Condition">
            <option value="used">Used</option>
            <option value="new">New</option>
          </select>
          <input className="input-field" placeholder="Fits make (optional)" value={form.fitsMake} onChange={set('fitsMake')} />
          <input className="input-field" placeholder="Fits model (optional)" value={form.fitsModel} onChange={set('fitsModel')} />
        </div>
      )}

      <div className="grid grid-cols-[2fr_1fr] gap-3">
        <input className="input-field" placeholder="Price" inputMode="numeric" value={form.price} onChange={set('price')} required />
        <select className="input-field" value={currency} onChange={(e) => setCurrency(e.target.value as Currency)} aria-label="Currency">
          {CURRENCIES.map((c) => <option key={c}>{c}</option>)}
        </select>
      </div>
      {category === 'car' && kind === 'rent' && (
        <select className="input-field" value={rentPeriod} onChange={(e) => setRentPeriod(e.target.value as RentPeriod)} aria-label="Price per">
          <option value="day">Per day</option>
          <option value="week">Per week</option>
          <option value="month">Per month</option>
        </select>
      )}

      <input className="input-field" placeholder="City" value={form.city} onChange={set('city')} required maxLength={60} />
      <textarea className="input-field min-h-[100px]" placeholder="Description (optional)" value={form.description} onChange={set('description')} maxLength={2000} />

      <fieldset className="space-y-2">
        <legend className="font-semibold mb-1">Contact (optional)</legend>
        <p className="text-sm text-gray-500">Buyers can always message you here. Add a number if they can also call you.</p>
        <input className="input-field" placeholder="Phone, e.g. +962 79 123 4567" type="tel" value={form.phone} onChange={set('phone')} />
        <label className="flex items-center gap-2">
          <input type="checkbox" checked={whatsapp} disabled={!form.phone} onChange={(e) => setWhatsapp(e.target.checked)} />
          Buyers can reach me on WhatsApp
        </label>
      </fieldset>

      <div>
        <p className="font-semibold mb-2">Photos ({photos.length}/{MAX_PHOTOS})</p>
        <div className="grid grid-cols-4 gap-2">
          {photos.map((photo, i) => (
            <div key={`${photo.name}-${i}`} className="relative aspect-square">
              <img src={URL.createObjectURL(photo)} alt={`Photo ${i + 1}`} className="w-full h-full object-cover rounded-lg" />
              {i === 0 && <span className="absolute bottom-1 left-1 rounded bg-black/60 px-1 text-xs text-white">Cover</span>}
              <button
                type="button"
                onClick={() => setPhotos(photos.filter((_, j) => j !== i))}
                aria-label={`Remove photo ${i + 1}`}
                className="absolute top-1 right-1 w-6 h-6 rounded-full bg-red-500 text-white"
              >
                ×
              </button>
            </div>
          ))}
          {photos.length < MAX_PHOTOS && (
            <label className="aspect-square rounded-lg border-2 border-dashed border-gray-300 dark:border-gray-600 flex items-center justify-center cursor-pointer text-blue-600">
              + Add
              <input type="file" accept="image/jpeg,image/png,image/webp" multiple className="hidden" onChange={(e) => addPhotos(e.target.files)} />
            </label>
          )}
        </div>
        <p className="text-xs text-gray-500 mt-1">Up to 8 photos, 5 MB each. The first one is the cover.</p>
      </div>

      {error && <p className="text-red-600" role="alert">{error}</p>}
      <button className="btn-primary w-full" disabled={saving}>{saving ? 'Publishing…' : 'Publish'}</button>
    </form>
  );
}
