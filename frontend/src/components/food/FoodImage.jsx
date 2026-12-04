import { Apple, Beef, CakeSlice, Milk, Package, Soup, Utensils, Wheat } from 'lucide-react'
import { cx } from '../ui'

const BY_CATEGORY = {
  'Cooked Meals': [Soup, 'from-orange-100 to-amber-200 text-orange-600/70 dark:from-orange-500/20 dark:to-amber-500/20'],
  'Bakery & Bread': [Wheat, 'from-amber-100 to-yellow-200 text-amber-600/70 dark:from-amber-500/20 dark:to-yellow-500/20'],
  'Fruits & Vegetables': [Apple, 'from-lime-100 to-emerald-200 text-emerald-600/70 dark:from-lime-500/20 dark:to-emerald-500/20'],
  'Dairy & Eggs': [Milk, 'from-sky-100 to-blue-200 text-sky-600/70 dark:from-sky-500/20 dark:to-blue-500/20'],
  'Packaged Food': [Package, 'from-stone-100 to-stone-300 text-stone-600/70 dark:from-stone-500/20 dark:to-stone-500/30'],
  'Meat & Fish': [Beef, 'from-rose-100 to-red-200 text-rose-600/70 dark:from-rose-500/20 dark:to-red-500/20'],
  Beverages: [CakeSlice, 'from-fuchsia-100 to-pink-200 text-fuchsia-600/70 dark:from-fuchsia-500/20 dark:to-pink-500/20'],
}

/** Donation photo, or a tasteful category-coloured placeholder when there is none. */
export default function FoodImage({ src, alt = '', category, className }) {
  if (src) return <img src={src} alt={alt} loading="lazy" className={cx('h-full w-full object-cover', className)} />
  const [Icon, tone] = BY_CATEGORY[category] || [Utensils, 'from-emerald-100 to-teal-200 text-emerald-600/70 dark:from-emerald-500/20 dark:to-teal-500/20']
  return (
    <div className={cx('flex h-full w-full items-center justify-center bg-gradient-to-br', tone, className)} role={alt ? 'img' : undefined} aria-label={alt || undefined}>
      <Icon className="h-14 w-14" aria-hidden="true" />
    </div>
  )
}
