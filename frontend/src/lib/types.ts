export interface PlatformStatus {
  name: string
  version: string
  phase: string
  serverTime: string
}

export interface User {
  id: string
  email: string
  nickname: string
  role: 'USER' | 'ADMIN'
  createdAt: string
}

export interface WallSummary {
  id: string
  shareCode: string
  title: string
  lifecycleStatus: 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'
  unlockAt: string
  locked: boolean
  acceptingMessages: boolean
  messageCount: number
}

export interface WallDetail extends WallSummary {
  recipientName: string | null
  intro: string | null
  maxMessages: number
  createdAt: string
}

export interface Decoration {
  slot: string
  kind: 'bauble' | 'bell' | 'gift' | 'letter'
  variant: 'champagne' | 'berry' | 'pine' | 'cream'
}

export interface PublicWall {
  shareCode: string
  title: string
  recipientName: string | null
  intro: string | null
  theme: Record<string, unknown>
  messageCount: number
  locked: boolean
  unlockAt: string
  acceptingMessages: boolean
  decorations: Decoration[]
}

export interface PrivateMessage {
  id: string
  content: string
  senderName: string | null
  displayMode: 'NAMED' | 'ANONYMOUS'
  createdAt: string
}

export interface SubmitResult {
  accepted: boolean
  messageCount: number
  decoration?: Decoration
}

export interface WallDraft {
  title: string
  recipientName: string
  intro: string
  unlockAt: string
}

export interface MessageDraft {
  content: string
  senderName: string
  displayMode: 'NAMED' | 'ANONYMOUS'
}

export interface QuarantinedMessage {
  id: string
  wallId: string
  shareCode: string
  wallTitle: string
  content: string
  senderName: string | null
  displayMode: 'NAMED' | 'ANONYMOUS'
  moderationStatus: 'QUARANTINED' | 'APPROVED' | 'REJECTED'
  reasonCode: string | null
  createdAt: string
}
