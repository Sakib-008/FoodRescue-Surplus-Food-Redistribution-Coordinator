import { Package, Tags } from 'lucide-react'
import CategoriesPage from './CategoriesPage.jsx'
import MyDonationsPage from './MyDonationsPage.jsx'

export default [
  { path: '/donor/donations', element: <MyDonationsPage />, roles: ['DONOR'], nav: { label: 'My donations', icon: Package, order: 20 } },
  { path: '/admin/categories', element: <CategoriesPage />, roles: ['ADMIN'], nav: { label: 'Categories', icon: Tags, order: 12 } },
]
