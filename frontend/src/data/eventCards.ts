import { newsEvents } from './newsEvents.ts'
import { questEvents } from './questEvents.ts'

import { expandedEvents } from './expandedEvents.ts'

export const eventCards = [...newsEvents, ...questEvents, ...expandedEvents]
