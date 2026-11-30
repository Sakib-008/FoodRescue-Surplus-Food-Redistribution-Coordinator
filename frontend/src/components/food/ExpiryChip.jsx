import { Clock } from 'lucide-react'
import { Badge } from '../ui'
import { expiryTone, timeLeft } from '../../lib/format.js'

const TONE = { urgent: 'danger', soon: 'warning', ok: 'neutral' }

/** "3 h left" chip: red under 3 h, amber under 24 h. */
export default function ExpiryChip({ iso }) {
  const left = timeLeft(iso)
  return <Badge tone={left === 'expired' ? 'neutral' : TONE[expiryTone(iso)]}><Clock className="h-3 w-3" aria-hidden="true" />{left === 'expired' ? 'Expired' : `Expires in ${left.replace(' left', '')}`}</Badge>
}
