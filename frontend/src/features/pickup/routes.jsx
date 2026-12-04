import { Truck } from 'lucide-react'
import PickupsPage from './PickupsPage.jsx'

export default [
  { path: '/volunteer/pickups', element: <PickupsPage />, roles: ['VOLUNTEER'], nav: { label: 'Pickups', icon: Truck, order: 20 } },
]
