import { useEffect, useId, useRef, useState } from 'react'
import type { AugmentOption } from '../../types/game'
import { getAugmentPresentation } from '../../utils/augmentPresentation'
import { eventCards } from '../../data/eventCards'

function AugmentEmblem({ kind }: { kind: string }) {
  const paths: Record<string, string> = {
    grant: 'M22 21h36v38H22z M29 29h22v22H29z M40 15v6 M40 59v6 M33 35h14 M40 28v24 M33 45h14',
    chip: 'M24 24h32v32H24z M32 32h16v16H32z M31 15v9 M40 15v9 M49 15v9 M31 56v9 M40 56v9 M49 56v9 M15 31h9 M15 40h9 M15 49h9 M56 31h9 M56 40h9 M56 49h9',
    energy: 'M44 13 23 43h15l-3 24 23-34H43z',
    orbit: 'M40 23a17 17 0 1 0 0 34 17 17 0 0 0 0-34 M13 52c-6-10 41-39 51-28S24 67 13 52 M57 15v10 M52 20h10',
    bio: 'M27 16c0 22 26 26 26 48 M53 16c0 22-26 26-26 48 M28 22h24 M32 32h16 M32 48h16 M28 58h24',
  }
  return <svg viewBox="0 0 80 80" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinejoin="miter" aria-hidden="true">
    <path d={paths[kind] ?? paths.chip} />
  </svg>
}

export function AugmentOptionCard({ augment, index, selected, disabled, onChoose, idPrefix }: {
  augment: AugmentOption; index: number; selected: boolean; disabled: boolean
  onChoose: (id: string) => void; idPrefix: string
}) {
  const view = getAugmentPresentation(augment)
  const normal = augment.normalEvent
  const card = normal && eventCards.find(event => event.id === normal.id)
  const image = card?.image
  const quest = normal?.questEvent ?? card?.questEvent ?? false
  if (normal) return <button type="button" className={`augment-option normal-event-option ${selected ? 'is-selected' : ''}`}
    data-theme={normal.grade === 1 ? 'gold' : normal.grade === 2 ? 'silver' : 'amber'}
    style={{ animationDelay: `${index * 70}ms` }} disabled={disabled} aria-pressed={selected}
    aria-labelledby={`${quest ? `${idPrefix}-quest-${index} ` : ''}${idPrefix}-title-${index}`} aria-describedby={`${idPrefix}-effect-${index}`} onClick={() => onChoose(augment.id)}>
    <span className="augment-option-top"><span className="augment-option-kind">
      {quest && <span className="quest-augment-label" id={`${idPrefix}-quest-${index}`}>퀘스트</span>}
      <span>{normal.grade}등급 · {quest ? '이벤트 증강' : '일반 이벤트'}</span></span><kbd>{index + 1}</kbd></span>
    {image && <span className="normal-event-choice-art"><img src={image} alt="" width="1024" height="1536" /></span>}
    <span className="augment-option-title" id={`${idPrefix}-title-${index}`}>{normal.title}</span>
    <span className="normal-event-choice-effects" id={`${idPrefix}-effect-${index}`}>
      {normal.effects.map(effect => <span key={effect.category}><span>{effect.category}</span>
        <strong className={Number(effect.rate) >= 0 ? 'up' : 'down'}>{Number(effect.rate) >= 0 ? '+' : ''}{Number((Number(effect.rate) * 100).toFixed(2))}%</strong></span>)}
      {!!normal.cashDelta && <span><span>참여 지원금</span><strong className="up">+{Number(normal.cashDelta).toLocaleString('ko-KR')}원</strong></span>}
    </span>
    <span className="augment-option-description">{normal.description}</span>
    <span className="augment-option-bottom"><span>{augment.durationMonths === 0 ? '선택 즉시 지급' : augment.durationMonths === 1 ? '이번 턴 결산 1회 적용' : `결산 ${augment.durationMonths}회 적용`}</span><span className="augment-selection-mark">{selected ? '◆ 선택됨' : '선택하기'}</span></span>
  </button>
  return <button type="button" className={`augment-option ${selected ? 'is-selected' : ''}`} data-theme={view.theme}
    style={{ animationDelay: `${index * 70}ms` }} disabled={disabled} aria-pressed={selected}
    aria-labelledby={`${idPrefix}-title-${index}`} aria-describedby={`${idPrefix}-effect-${index}`}
    onClick={() => onChoose(augment.id)}>
    <span className="augment-option-top"><span>{view.type}</span><kbd>{index + 1}</kbd></span>
    <span className="augment-option-art"><span className="augment-orbit-ring" /><span className="augment-emblem"><AugmentEmblem kind={view.icon} /></span></span>
    <span className="augment-option-title" id={`${idPrefix}-title-${index}`}>{augment.title}</span>
    <span className="augment-option-target">{view.target}</span>
    <span className="augment-option-effect"><strong>{view.value}</strong><span>{view.unit}</span></span>
    <span className="augment-option-caption">{view.caption}</span>
    <span className="augment-option-description">{view.description}</span>
    <span className="sr-only" id={`${idPrefix}-effect-${index}`}>{augment.description}</span>
    <span className="augment-option-bottom"><span>{view.duration}</span><span className="augment-selection-mark">{selected ? '◆ 선택됨' : '선택하기'}</span></span>
  </button>
}

export default function AugmentChoiceDialog({ month, augments, busy, blocked, notice, onConfirm, onRefresh }: {
  month: number; augments: AugmentOption[]; busy: boolean; blocked: boolean; notice: string
  onConfirm: (id: string) => void; onRefresh: () => void
}) {
  const dialog = useRef<HTMLDialogElement>(null)
  const id = useId()
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const selected = augments.find(augment => augment.id === selectedId)

  useEffect(() => {
    const element = dialog.current
    if (element && !element.open) element.showModal()
    return () => { if (element?.open) element.close() }
  }, [])

  return <dialog ref={dialog} className="augment-choice-dialog" aria-labelledby={`${id}-heading`}
    aria-describedby={`${id}-instructions`} aria-busy={busy} onCancel={event => event.preventDefault()}
    onKeyDown={event => {
      if (busy || blocked || !/^[1-3]$/.test(event.key)) return
      const option = augments[Number(event.key) - 1]
      if (option) { event.preventDefault(); setSelectedId(option.id) }
    }}>
    <div className="augment-selection-shell">
      <header className="augment-selection-header">
        <div className="augment-heading-ornament" aria-hidden="true"><span /><i>◆</i><span /></div>
        <span className="augment-selection-eyebrow">GALAXY EXCHANGE <span>/</span> {String(month).padStart(2, '0')} MONTH</span>
        <h2 id={`${id}-heading`}>일반 이벤트를 선택하세요</h2>
        <p id={`${id}-instructions`}>{month}월 투자에 적용할 이벤트를 하나 선택하세요. 선택한 카드가 이번 턴의 증강입니다.</p>
      </header>
      <div className="augment-options" role="group" aria-label="이번 달 일반 이벤트 선택지">
        {augments.map((augment, index) => <AugmentOptionCard key={augment.id} augment={augment} index={index}
          selected={selectedId === augment.id} disabled={busy || blocked} onChoose={setSelectedId} idPrefix={id} />)}
      </div>
      <footer className="augment-selection-footer">
        <div className="augment-selection-summary" aria-live="polite"><span>{selected?.normalEvent?.questEvent ? '선택한 퀘스트 이벤트' : selected ? '선택한 일반 이벤트' : '하나의 선택, 새로운 전략'}</span>
          <strong>{selected?.title ?? '카드를 눌러 효과를 비교하세요'}</strong></div>
        <button className="augment-confirm-selection" type="button" disabled={!selected || busy || blocked}
          onClick={() => { if (selected && !busy && !blocked) onConfirm(selected.id) }}>
          {busy ? '적용 중…' : '선택 확정'}<span aria-hidden="true">→</span>
        </button>
        <p className="augment-choice-keyboard"><kbd>1</kbd><kbd>2</kbd><kbd>3</kbd> 카드 선택 <span>·</span> 선택 후 투자가 시작됩니다</p>
        {!busy && notice && <p className="augment-choice-error" role="alert">{notice}</p>}
        {blocked && <button className="augment-reload" type="button" onClick={onRefresh}>저장된 게임 다시 불러오기</button>}
      </footer>
    </div>
  </dialog>
}
