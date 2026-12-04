import { ClipboardList, Inbox } from 'lucide-react'
import IncomingRequestsPage from './IncomingRequestsPage.jsx'
import MyRequestsPage from './MyRequestsPage.jsx'
import RequestDonationPage from './RequestDonationPage.jsx'

export default [
  { path: '/donations/:id/request', element: <RequestDonationPage />, roles: ['RECIPIENT'] },
  { path: '/recipient/requests', element: <MyRequestsPage />, roles: ['RECIPIENT'], nav: { label: 'My requests', icon: ClipboardList, order: 40 } },
  { path: '/donor/requests', element: <IncomingRequestsPage />, roles: ['DONOR'], nav: { label: 'Incoming requests', icon: Inbox, order: 25 } },
]
