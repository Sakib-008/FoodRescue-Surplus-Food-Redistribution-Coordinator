import { Search, Sparkles } from 'lucide-react'
import BrowsePage from './BrowsePage.jsx'
import DonationDetailPage from './DonationDetailPage.jsx'
import RecommendedPage from './RecommendedPage.jsx'

export default [
  { path: '/browse', element: <BrowsePage />, roles: ['RECIPIENT', 'DONOR', 'VOLUNTEER'], nav: { label: 'Browse food', icon: Search, order: 30 } },
  { path: '/recommended', element: <RecommendedPage />, roles: ['RECIPIENT'], nav: { label: 'Best matches', icon: Sparkles, order: 35 } },
  { path: '/donations/:id', element: <DonationDetailPage />, roles: ['RECIPIENT', 'DONOR', 'VOLUNTEER'] },
]
