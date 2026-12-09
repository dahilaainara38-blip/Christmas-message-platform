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

export type ThemeBackground = 'snow-night' | 'forest-dawn'
export type ThemePalette =
  | 'winter-wonderland'
  | 'champagne-gold'
  | 'snow-silver'
export type ThemeTopper = 'star' | 'snowflake' | 'ribbon'

export interface ThemeConfig {
  schemaVersion: number
  templateKey: string
  templateVersion: number
  background: ThemeBackground
  palette: ThemePalette
  topper: ThemeTopper
  decorationKinds?: string[]
}

export interface ThemeSelection {
  background: ThemeBackground
  palette: ThemePalette
  topper: ThemeTopper
}

export interface ThemeOptions {
  backgrounds: ThemeBackground[]
  palettes: ThemePalette[]
  toppers: ThemeTopper[]
}

export interface ThemeTemplate {
  templateKey: string
  displayName: string
  rendererKey: string
  schemaVersion: number
  options: ThemeOptions
  defaultConfig: ThemeConfig
}

export interface WallTheme {
  wallId: string
  config: ThemeConfig
  options: ThemeOptions
  defaultConfig: ThemeConfig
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
  theme: ThemeConfig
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
  openedAt?: string | null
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
  moderationStatus: 'QUARANTINED' | 'APPROVED' | 'HIDDEN' | 'REJECTED'
  reasonCode: string | null
  createdAt: string
}

export interface AdminReport {
  id: string
  wallId: string
  messageId: string
  wallTitle: string
  content: string
  reasonCode: string
  detail: string | null
  status: string
  messageStatus: string
  createdAt: string
}

export interface CaptchaChallenge {
  challengeId: string
  prompt: string
  expiresAt: string
}

export interface CaptchaVerification {
  token: string
  expiresAt: string
}
