import React, { useCallback, useEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'

const DEFAULT_APPS = [
  { id: 'instagram', name: 'Instagram', color: 'instagram', saved: '34 min', pauses: 18 },
  { id: 'tiktok', name: 'TikTok', color: 'tiktok', saved: '21 min', pauses: 11 },
  { id: 'youtube', name: 'YouTube', color: 'youtube', saved: '15 min', pauses: 7 },
  { id: 'reddit', name: 'Reddit', color: 'reddit', saved: '8 min', pauses: 4 },
  { id: 'x', name: 'X', color: 'x', saved: '12 min', pauses: 6 },
  { id: 'facebook', name: 'Facebook', color: 'facebook', saved: '10 min', pauses: 5 },
]

const WEEK = [
  { day: 'Mon', minutes: 14 },
  { day: 'Tue', minutes: 26 },
  { day: 'Wed', minutes: 18 },
  { day: 'Thu', minutes: 31 },
  { day: 'Fri', minutes: 22 },
  { day: 'Sat', minutes: 38 },
  { day: 'Sun', minutes: 29 },
]

const NAV_ITEMS = [
  { id: 'home', label: 'Home', icon: 'home' },
  { id: 'insights', label: 'Insights', icon: 'chart' },
  { id: 'apps', label: 'Apps', icon: 'grid' },
  { id: 'settings', label: 'Settings', icon: 'settings' },
]

function useStoredState(key, fallback) {
  const [value, setValue] = useState(() => {
    try {
      const stored = window.localStorage.getItem(key)
      return stored === null ? fallback : JSON.parse(stored)
    } catch {
      return fallback
    }
  })

  useEffect(() => {
    try {
      window.localStorage.setItem(key, JSON.stringify(value))
    } catch {
      // The experience remains fully usable when storage is unavailable.
    }
  }, [key, value])

  return [value, setValue]
}

function keepFocusInside(event, container) {
  if (event.key !== 'Tab' || !container) return
  const focusable = [...container.querySelectorAll('button:not(:disabled), input:not(:disabled), a[href], [tabindex]:not([tabindex="-1"])')]
    .filter((element) => !element.closest('[inert]'))
  if (!focusable.length) return
  const first = focusable[0]
  const last = focusable[focusable.length - 1]
  if (event.shiftKey && (document.activeElement === first || !container.contains(document.activeElement))) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && (document.activeElement === last || !container.contains(document.activeElement))) {
    event.preventDefault()
    first.focus()
  }
}

function Icon({ name, size = 22, strokeWidth = 1.9 }) {
  const paths = {
    home: <><path d="M3.5 10.6 12 3.7l8.5 6.9"/><path d="M5.7 9.3v10h12.6v-10M9.3 19.3v-5.8h5.4v5.8"/></>,
    chart: <><path d="M4 19V9.5M10 19V5M16 19v-7M22 19V2" transform="translate(-1)"/><path d="M2.5 19.5h19"/></>,
    grid: <><rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/></>,
    settings: <><circle cx="12" cy="12" r="3.2"/><path d="M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-2.83 2.83-.06-.06a1.7 1.7 0 0 0-1.88-.34 1.7 1.7 0 0 0-1.03 1.56V21h-4v-.08A1.7 1.7 0 0 0 8.95 19.4a1.7 1.7 0 0 0-1.88.34l-.06.06-2.83-2.83.06-.06A1.7 1.7 0 0 0 4.58 15 1.7 1.7 0 0 0 3 14H3v-4h.08A1.7 1.7 0 0 0 4.6 8.95a1.7 1.7 0 0 0-.34-1.88l-.06-.06 2.83-2.83.06.06A1.7 1.7 0 0 0 8.97 4.6 1.7 1.7 0 0 0 10 3.03V3h4v.08a1.7 1.7 0 0 0 1.05 1.52 1.7 1.7 0 0 0 1.88-.34l.06-.06 2.83 2.83-.06.06A1.7 1.7 0 0 0 19.4 9c.16.4.56.96 1.53 1H21v4h-.08A1.7 1.7 0 0 0 19.4 15Z"/></>,
    arrow: <><path d="M5 12h14M14 7l5 5-5 5"/></>,
    search: <><circle cx="11" cy="11" r="7"/><path d="m16.2 16.2 4.3 4.3"/></>,
    chevron: <path d="m9 5 7 7-7 7"/>,
    accessibility: <><circle cx="12" cy="4" r="2"/><path d="M5 8.5h14M12 6v15M8 21l4-7 4 7"/></>,
    clock: <><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></>,
    shield: <path d="M12 2.8 19 6v5.2c0 4.5-3 8.2-7 10-4-1.8-7-5.5-7-10V6l7-3.2Z"/>,
    moon: <path d="M20 15.2A8.5 8.5 0 0 1 8.8 4a8.5 8.5 0 1 0 11.2 11.2Z"/>,
    bell: <><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M9.5 21h5"/></>,
    sparkle: <><path d="m12 2 1.5 5.1L18 10l-4.5 2.9L12 18l-1.5-5.1L6 10l4.5-2.9L12 2Z"/><path d="m19 16 .7 2.3L22 19.5l-2.3 1.2L19 23l-.7-2.3-2.3-1.2 2.3-1.2L19 16Z"/></>,
    close: <><path d="m6 6 12 12M18 6 6 18"/></>,
    check: <path d="m5 12 4.5 4.5L19 7"/>,
    plus: <path d="M12 5v14M5 12h14"/>,
    info: <><circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.2v.1"/></>,
    sound: <><path d="M5 9v6h4l5 4V5L9 9H5Z"/><path d="M17 9a4 4 0 0 1 0 6M19.5 6.5a8 8 0 0 1 0 11"/></>,
    type: <><path d="M4 6V3h16v3M8 21h8M12 3v18"/></>,
    contrast: <><circle cx="12" cy="12" r="9"/><path d="M12 3v18"/><path d="M12 3a9 9 0 0 1 0 18Z" fill="currentColor" stroke="none"/></>,
    motion: <><path d="M4 7h10a3 3 0 0 1 0 6H8"/><path d="M4 17h6M2 11h7"/></>,
  }

  return (
    <svg className="icon" width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={strokeWidth} strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {paths[name]}
    </svg>
  )
}

function BrandMark({ size = 36 }) {
  return (
    <span className="brand-mark" style={{ width: size, height: size }} aria-hidden="true">
      <span />
    </span>
  )
}

function AppIcon({ app, size = 'md' }) {
  return (
    <span className={`app-icon app-icon--${app.color} app-icon--${size}`} aria-hidden="true">
      {app.iconUrl && <img src={app.iconUrl} alt="" />}
      {app.id === 'instagram' && <span className="instagram-glyph"><i /></span>}
      {app.id === 'tiktok' && <span className="tiktok-glyph">♪</span>}
      {app.id === 'youtube' && <span className="youtube-glyph" />}
      {app.id === 'reddit' && <span className="reddit-glyph">r/</span>}
      {app.id === 'x' && <span className="x-glyph">𝕏</span>}
      {app.id === 'facebook' && <span className="facebook-glyph">f</span>}
    </span>
  )
}

function Toggle({ checked, onChange, label, description, disabled = false }) {
  return (
    <label className={`toggle-row ${disabled ? 'is-disabled' : ''}`}>
      <span className="toggle-copy">
        <span className="toggle-label">{label}</span>
        {description && <span className="toggle-description">{description}</span>}
      </span>
      <input type="checkbox" checked={checked} onChange={(event) => onChange(event.target.checked)} disabled={disabled} />
      <span className="switch" aria-hidden="true"><span /></span>
    </label>
  )
}

function StatusBar() {
  const [time, setTime] = useState(() => new Date())

  useEffect(() => {
    const interval = window.setInterval(() => setTime(new Date()), 60000)
    return () => window.clearInterval(interval)
  }, [])

  return (
    <div className="status-bar" aria-hidden="true">
      <span>{time.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
      <div className="status-icons"><span className="signal" /><span className="wifi" /><span className="battery"><i /></span></div>
    </div>
  )
}

function PageHeader({ eyebrow, title, action }) {
  return (
    <header className="page-header">
      <div>
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
      </div>
      {action}
    </header>
  )
}

function Home({ apps, enabledApps, onStartPause, onNavigate, onOpenAccessibility, nativeState, onOpenSystemAccessibility }) {
  const protectedApps = apps.filter((app) => enabledApps[app.id])
  const nativeStats = nativeState?.stats
  const reclaimed = nativeStats
    ? nativeStats.minutes >= 60
      ? `${Math.floor(nativeStats.minutes / 60)}h ${nativeStats.minutes % 60}m`
      : `${nativeStats.minutes}m`
    : '1h 48m'
  const closeRate = nativeStats?.attempts
    ? `${Math.round((nativeStats.avoided / nativeStats.attempts) * 100)}%`
    : nativeStats ? '0%' : '72%'

  return (
    <main id="main-content" className="page home-page" tabIndex="-1">
      <PageHeader
        eyebrow="Friday, 17 July"
        title={<>Good evening,<br /><span>you’ve got this.</span></>}
        action={<button className="avatar-button" aria-label="Open settings" onClick={() => onNavigate('settings')}>AH<span className="online-dot" /></button>}
      />

      {nativeState && (
        <button
          className={`native-service-banner ${nativeState.serviceEnabled ? 'is-active' : 'needs-setup'}`}
          onClick={onOpenSystemAccessibility}
        >
          <span className="native-service-icon"><Icon name={nativeState.serviceEnabled ? 'shield' : 'accessibility'} size={22} /></span>
          <span>
            <strong>{nativeState.serviceEnabled ? 'App interventions are active' : 'Finish Android setup'}</strong>
            <small>{nativeState.serviceEnabled ? 'Selected apps will trigger a mindful pause' : 'Tap to enable the one sec accessibility service'}</small>
          </span>
          <Icon name="chevron" size={19} />
        </button>
      )}

      <section className="hero-card" aria-labelledby="hero-title">
        <div className="hero-copy">
          <span className="pill"><Icon name="sparkle" size={15} /> YOUR WEEK</span>
          <h2 id="hero-title">{reclaimed}</h2>
          <p>of intentional time reclaimed</p>
        </div>
        <div className="hero-visual" aria-hidden="true">
          <div className="orbit orbit-one"><span /></div>
          <div className="orbit orbit-two" />
          <BrandMark size={64} />
        </div>
        <div className="hero-footer">
          <div><strong>{nativeStats?.attempts ?? 38}</strong><span>pauses</span></div>
          <div><strong>{closeRate}</strong><span>closed app</span></div>
          <div><strong>6 days</strong><span>mindful streak</span></div>
        </div>
      </section>

      <section className="section-block" aria-labelledby="pause-heading">
        <div className="section-heading">
          <div><p className="eyebrow">MINDFUL PAUSE</p><h2 id="pause-heading">Try an intervention</h2></div>
          <button className="text-button" onClick={() => onNavigate('apps')}>Manage</button>
        </div>

        <div className="quick-apps" role="list" aria-label="Protected apps">
          {protectedApps.slice(0, 3).map((app) => (
            <button key={app.id} className="quick-app" role="listitem" onClick={() => onStartPause(app)} aria-label={`Start a mindful pause before ${app.name}`}>
              <AppIcon app={app} size="lg" />
              <span>{app.name}</span>
            </button>
          ))}
          <button className="quick-app" role="listitem" onClick={() => onNavigate('apps')} aria-label="Add another protected app">
            <span className="add-app"><Icon name="plus" size={25} /></span>
            <span>Add app</span>
          </button>
        </div>
      </section>

      <button className="accessibility-banner" onClick={onOpenAccessibility}>
        <span className="banner-icon"><Icon name="accessibility" size={25} /></span>
        <span><strong>Accessibility controls</strong><small>Motion, text, contrast & spoken cues</small></span>
        <Icon name="chevron" size={19} />
      </button>

      <section className="daily-note" aria-labelledby="note-heading">
        <div className="note-number">01</div>
        <div>
          <p className="eyebrow">A SMALL REMINDER</p>
          <h2 id="note-heading">The urge will pass, even if you don’t act on it.</h2>
        </div>
      </section>
    </main>
  )
}

function Insights({ apps }) {
  const max = Math.max(...WEEK.map((item) => item.minutes))

  return (
    <main id="main-content" className="page insights-page" tabIndex="-1">
      <PageHeader eyebrow="YOUR PROGRESS" title="Small pauses, big difference." />

      <section className="insight-summary" aria-labelledby="summary-heading">
        <div>
          <p className="eyebrow">TIME RECLAIMED</p>
          <h2 id="summary-heading">2h 58m</h2>
          <p><span className="trend"><Icon name="arrow" size={14} /> 18%</span> from last week</p>
        </div>
        <div className="donut" aria-label="72 percent of pauses led to closing the app"><span><strong>72%</strong><small>let go</small></span></div>
      </section>

      <section className="chart-card" aria-labelledby="chart-heading">
        <div className="section-heading compact">
          <div><p className="eyebrow">LAST 7 DAYS</p><h2 id="chart-heading">Minutes saved</h2></div>
          <span className="chart-total">178 min</span>
        </div>
        <div className="bar-chart" aria-hidden="true">
          {WEEK.map((item, index) => (
            <div className="bar-column" key={item.day}>
              <span className="bar-value">{item.minutes}</span>
              <div className={`bar ${index === 6 ? 'is-today' : ''}`} style={{ height: `${(item.minutes / max) * 100}%` }} />
              <span className="bar-day">{item.day.slice(0, 1)}</span>
            </div>
          ))}
        </div>
        <table className="sr-only">
          <caption>Minutes saved during the last seven days</caption>
          <thead><tr><th>Day</th><th>Minutes</th></tr></thead>
          <tbody>{WEEK.map((item) => <tr key={item.day}><td>{item.day}</td><td>{item.minutes}</td></tr>)}</tbody>
        </table>
      </section>

      <section className="section-block" aria-labelledby="top-apps-heading">
        <div className="section-heading"><h2 id="top-apps-heading">Where you paused</h2><button className="text-button">This week</button></div>
        <div className="app-stats-list">
          {apps.slice(0, 3).map((app, index) => (
            <div className="app-stat" key={app.id}>
              <span className="rank">0{index + 1}</span>
              <AppIcon app={app} />
              <span className="app-stat-copy"><strong>{app.name}</strong><small>{app.pauses} mindful pauses</small></span>
              <strong className="saved-time">{app.saved}</strong>
            </div>
          ))}
        </div>
      </section>
    </main>
  )
}

function AppsPage({ apps, enabledApps, setEnabledApps, onStartPause, onToast }) {
  const [query, setQuery] = useState('')
  const activeCount = apps.filter((app) => enabledApps[app.id]).length
  const normalizedQuery = query.trim().toLocaleLowerCase()
  const visibleApps = normalizedQuery
    ? apps.filter((app) => app.name.toLocaleLowerCase().includes(normalizedQuery) || app.packageName?.toLocaleLowerCase().includes(normalizedQuery))
    : apps

  const toggleApp = (app, enabled) => {
    setEnabledApps((current) => ({ ...current, [app.id]: enabled }))
    onToast(`${app.name} protection ${enabled ? 'turned on' : 'turned off'}`)
  }

  return (
    <main id="main-content" className="page apps-page" tabIndex="-1">
      <PageHeader eyebrow="APP PROTECTION" title="Pause the autopilot." />

      <section className="protection-status" aria-label={`${activeCount} apps protected`}>
        <div className="shield-stack"><Icon name="shield" size={31} /><span>{activeCount}</span></div>
        <div><strong>{activeCount} apps protected</strong><p>one sec is ready when the urge hits.</p></div>
      </section>

      <section className="section-block" aria-labelledby="protected-heading">
        <div className="section-heading compact"><div><p className="eyebrow">ON THIS PHONE</p><h2 id="protected-heading">Installed apps</h2></div><span className="app-count">{apps.length}</span></div>
        <label className="app-search">
          <span className="sr-only">Search installed apps</span>
          <Icon name="search" size={19} />
          <input value={query} onChange={(event) => setQuery(event.target.value)} type="search" placeholder="Search installed apps" autoComplete="off" />
        </label>
        <div className="managed-app-list">
          {visibleApps.map((app) => (
            <div className="managed-app" key={app.id}>
              <button className="app-main" onClick={() => enabledApps[app.id] && onStartPause(app)} disabled={!enabledApps[app.id]} aria-label={`${app.name}${enabledApps[app.id] ? ', preview intervention' : ', protection off'}`}>
                <AppIcon app={app} />
                <span><strong>{app.name}</strong><small>{enabledApps[app.id] ? `${app.pauses} pauses this week` : 'Not protected'}</small></span>
              </button>
              <label className="compact-switch">
                <span className="sr-only">Protect {app.name}</span>
                <input type="checkbox" checked={Boolean(enabledApps[app.id])} onChange={(event) => toggleApp(app, event.target.checked)} />
                <span className="switch" aria-hidden="true"><span /></span>
              </label>
            </div>
          ))}
          {visibleApps.length === 0 && <p className="empty-app-search">No installed app matches “{query}”.</p>}
        </div>
      </section>

      <div className="how-it-works">
        <span><Icon name="info" size={20} /></span>
        <p><strong>How it works on Android</strong>Accessibility access notices when a protected app opens, then one sec gives you a quiet moment to choose.</p>
      </div>
    </main>
  )
}

function Settings({ access, setAccess, pauseLength, setPauseLength, onOpenAccessibility, onToast, nativeState, onOpenSystemAccessibility }) {
  const options = [5, 10, 15]

  return (
    <main id="main-content" className="page settings-page" tabIndex="-1">
      <PageHeader eyebrow="MAKE IT YOURS" title="Settings" />

      <button className="settings-profile" onClick={() => onToast('Profile details opened')}>
        <span className="profile-avatar">AH</span>
        <span><strong>Adnane</strong><small>Mindful since July 2026</small></span>
        <Icon name="chevron" size={20} />
      </button>

      <section className="settings-group" aria-labelledby="intervention-settings">
        <p className="group-title" id="intervention-settings">INTERVENTION</p>
        <div className="settings-card">
          <div className="setting-static">
            <span className="setting-icon sage"><Icon name="clock" /></span>
            <span className="setting-copy"><strong>Pause duration</strong><small>How long to breathe before choosing</small></span>
          </div>
          <div className="segmented-control" aria-label="Pause duration">
            {options.map((option) => <button key={option} className={pauseLength === option ? 'active' : ''} onClick={() => setPauseLength(option)} aria-pressed={pauseLength === option}>{option}s</button>)}
          </div>
          <Toggle checked={access.spokenCues} onChange={(value) => setAccess({ ...access, spokenCues: value })} label="Spoken breathing cues" description="Hear inhale and exhale prompts" />
        </div>
      </section>

      {nativeState && (
        <section className="settings-group" aria-labelledby="android-access-settings">
          <p className="group-title" id="android-access-settings">ANDROID ACCESS</p>
          <button className={`settings-link native-access-link ${nativeState.serviceEnabled ? 'is-active' : ''}`} onClick={onOpenSystemAccessibility}>
            <span className="setting-icon sage"><Icon name="shield" /></span>
            <span>
              <strong>App detection service</strong>
              <small>{nativeState.serviceEnabled ? 'Enabled · selected apps are protected' : 'Setup required · tap to open system settings'}</small>
            </span>
            <Icon name="chevron" size={20} />
          </button>
        </section>
      )}

      <section className="settings-group" aria-labelledby="accessibility-settings">
        <p className="group-title" id="accessibility-settings">ACCESSIBILITY</p>
        <button className="settings-link featured" onClick={onOpenAccessibility}>
          <span className="setting-icon yellow"><Icon name="accessibility" /></span>
          <span><strong>Accessibility</strong><small>{[access.largeText && 'Large text', access.highContrast && 'High contrast', access.reduceMotion && 'Reduced motion'].filter(Boolean).join(' · ') || 'Use your preferred experience'}</small></span>
          <Icon name="chevron" size={20} />
        </button>
      </section>

      <section className="settings-group" aria-labelledby="general-settings">
        <p className="group-title" id="general-settings">GENERAL</p>
        <div className="settings-card link-list">
          <button className="settings-link" onClick={() => onToast('Quiet hours are set from 10 PM to 7 AM')}><span className="setting-icon lavender"><Icon name="moon" /></span><span><strong>Quiet hours</strong><small>10:00 PM – 7:00 AM</small></span><Icon name="chevron" size={20} /></button>
          <button className="settings-link" onClick={() => onToast('Notification preferences opened')}><span className="setting-icon blue"><Icon name="bell" /></span><span><strong>Notifications</strong><small>Weekly mindful summary</small></span><Icon name="chevron" size={20} /></button>
          <button className="settings-link" onClick={() => onToast('Your activity stays on this device')}><span className="setting-icon sage"><Icon name="shield" /></span><span><strong>Privacy</strong><small>Your data stays on this device</small></span><Icon name="chevron" size={20} /></button>
        </div>
      </section>

      <p className="version">one sec for Android · prototype 1.0</p>
    </main>
  )
}

function AccessibilitySheet({ open, onClose, access, setAccess }) {
  const headingRef = useRef(null)
  const sheetRef = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    const previous = document.activeElement
    window.setTimeout(() => headingRef.current?.focus(), 30)
    const onKeyDown = (event) => {
      if (event.key === 'Escape') onClose()
      keepFocusInside(event, sheetRef.current)
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      previous?.focus?.()
    }
  }, [open, onClose])

  if (!open) return null

  return (
    <div className="sheet-layer" role="presentation" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section className="bottom-sheet" ref={sheetRef} role="dialog" aria-modal="true" aria-labelledby="access-title">
        <div className="sheet-handle" aria-hidden="true" />
        <div className="sheet-header">
          <div><p className="eyebrow">ACCESSIBILITY</p><h2 id="access-title" ref={headingRef} tabIndex="-1">Make one sec work for you.</h2></div>
          <button className="icon-button" onClick={onClose} aria-label="Close accessibility settings"><Icon name="close" /></button>
        </div>
        <p className="sheet-intro">Every pause should feel calm and usable. These choices are saved on this device.</p>
        <div className="access-options">
          <div className="access-row"><span className="setting-icon yellow"><Icon name="type" /></span><Toggle checked={access.largeText} onChange={(value) => setAccess({ ...access, largeText: value })} label="Larger text" description="Increase key text and touch targets" /></div>
          <div className="access-row"><span className="setting-icon ink"><Icon name="contrast" /></span><Toggle checked={access.highContrast} onChange={(value) => setAccess({ ...access, highContrast: value })} label="High contrast" description="Use stronger borders and colors" /></div>
          <div className="access-row"><span className="setting-icon lavender"><Icon name="motion" /></span><Toggle checked={access.reduceMotion} onChange={(value) => setAccess({ ...access, reduceMotion: value })} label="Reduce motion" description="Replace breathing animation with a timer" /></div>
          <div className="access-row"><span className="setting-icon blue"><Icon name="sound" /></span><Toggle checked={access.spokenCues} onChange={(value) => setAccess({ ...access, spokenCues: value })} label="Spoken cues" description="Announce each breathing phase" /></div>
        </div>
        <button className="primary-button" onClick={onClose}>Save preferences <Icon name="check" /></button>
        <p className="keyboard-hint">Tip: press <kbd>Esc</kbd> to close dialogs. All controls are keyboard accessible.</p>
      </section>
    </div>
  )
}

function PauseIntervention({ app, duration, access, onClose, onComplete }) {
  const [remaining, setRemaining] = useState(duration)
  const headingRef = useRef(null)
  const dialogRef = useRef(null)
  const done = remaining <= 0
  const phase = remaining > Math.ceil(duration / 2) ? 'Breathe in' : 'Breathe out'

  useEffect(() => {
    const previous = document.activeElement
    window.setTimeout(() => headingRef.current?.focus(), 30)
    return () => previous?.focus?.()
  }, [])

  useEffect(() => {
    if (done) return undefined
    const timer = window.setInterval(() => {
      setRemaining((current) => Math.max(0, current - 1))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [done])

  useEffect(() => {
    const onKeyDown = (event) => {
      if (event.key === 'Escape') onClose('Pause dismissed')
      keepFocusInside(event, dialogRef.current)
    }
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [onClose])

  const cue = done ? 'Pause complete. Choose whether to continue.' : `${phase}. ${remaining} seconds remaining.`

  return (
    <div className="intervention" ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby="pause-title">
      <div className="intervention-top">
        <BrandMark size={32} />
        <span>one sec</span>
        <button className="icon-button subtle" onClick={() => onClose('Pause dismissed')} aria-label="Close mindful pause"><Icon name="close" /></button>
      </div>

      <div className="intervention-content">
        <div className="app-context"><AppIcon app={app} /><span>Opening {app.name}</span></div>
        <h2 id="pause-title" ref={headingRef} tabIndex="-1">Take one intentional breath.</h2>
        <p>You don’t need to decide yet. Just notice the urge.</p>

        <div className={`breathing-space ${done ? 'is-done' : ''} ${access.reduceMotion ? 'no-motion' : ''}`}>
          <div className="breathing-rings" aria-hidden="true"><span /><span /><span /></div>
          <div className="breathing-core">
            {done ? <Icon name="check" size={40} /> : <><strong>{remaining}</strong><small>seconds</small></>}
          </div>
        </div>

        <div className="phase-label" aria-hidden="true">{done ? 'Pause complete' : phase}</div>
        <div className="sr-only" aria-live={access.spokenCues ? 'assertive' : 'off'} aria-atomic="true">{cue}</div>
      </div>

      <div className="intervention-actions">
        <button className="leave-button" onClick={() => onComplete(false)}><Icon name="check" /> I’m done here</button>
        <button className="continue-button" onClick={() => onComplete(true)} disabled={!done}>Continue to {app.name} <Icon name="arrow" /></button>
        {!done && <button className="skip-button" onClick={() => setRemaining(0)}>Skip countdown</button>}
      </div>
    </div>
  )
}

function BottomNav({ active, onChange }) {
  return (
    <nav className="bottom-nav" aria-label="Main navigation">
      {NAV_ITEMS.map((item) => (
        <button key={item.id} className={active === item.id ? 'active' : ''} onClick={() => onChange(item.id)} aria-current={active === item.id ? 'page' : undefined}>
          <span className="nav-icon"><Icon name={item.icon} size={21} /></span>
          <span>{item.label}</span>
        </button>
      ))}
    </nav>
  )
}

function App() {
  const nativeBridgeAvailable = Boolean(window.AndroidBridge?.getState)
  const [activeTab, setActiveTab] = useState('home')
  const [selectedApp, setSelectedApp] = useState(null)
  const [accessSheetOpen, setAccessSheetOpen] = useState(false)
  const [toast, setToast] = useState('')
  const [nativeState, setNativeState] = useState(null)
  const [nativeHydrated, setNativeHydrated] = useState(!nativeBridgeAvailable)
  const [apps, setApps] = useState(DEFAULT_APPS)
  const [enabledApps, setEnabledApps] = useStoredState('one-sec-apps', { instagram: true, tiktok: true, youtube: true, reddit: false, x: false, facebook: false })
  const [pauseLength, setPauseLength] = useStoredState('one-sec-duration', 5)
  const [access, setAccess] = useStoredState('one-sec-accessibility', {
    largeText: false,
    highContrast: false,
    reduceMotion: window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false,
    spokenCues: true,
  })

  useEffect(() => {
    document.documentElement.classList.toggle('large-text', access.largeText)
    document.documentElement.classList.toggle('high-contrast', access.highContrast)
    document.documentElement.classList.toggle('reduce-motion', access.reduceMotion)
  }, [access])

  useEffect(() => {
    if (!nativeBridgeAvailable) return undefined
    document.documentElement.classList.add('native-app')

    const refreshNativeState = () => {
      try {
        const nextState = JSON.parse(window.AndroidBridge.getState())
        setNativeState(nextState)
        if (Array.isArray(nextState.installedApps) && Array.isArray(nextState.protectedPackages)) {
          setApps(nextState.installedApps)
          setEnabledApps(Object.fromEntries(nextState.installedApps.map((app) => [app.id, nextState.protectedPackages.includes(app.packageName)])))
        }
        if (nextState.settings?.duration) setPauseLength(nextState.settings.duration)
        setNativeHydrated(true)
      } catch {
        setToast('Could not read Android service state')
      }
    }

    refreshNativeState()
    window.addEventListener('one-sec-native-state', refreshNativeState)
    return () => {
      window.removeEventListener('one-sec-native-state', refreshNativeState)
      document.documentElement.classList.remove('native-app')
    }
  }, [nativeBridgeAvailable, setEnabledApps, setPauseLength])

  useEffect(() => {
    if (!nativeBridgeAvailable || !nativeHydrated) return
    const packages = apps.filter((app) => enabledApps[app.id]).map((app) => app.packageName || app.id)
    window.AndroidBridge.setProtectedPackages(JSON.stringify(packages))
  }, [apps, enabledApps, nativeBridgeAvailable, nativeHydrated])

  useEffect(() => {
    if (!nativeBridgeAvailable || !nativeHydrated) return
    window.AndroidBridge.setSettings(JSON.stringify({ duration: pauseLength }))
  }, [nativeBridgeAvailable, nativeHydrated, pauseLength])

  useEffect(() => {
    if (!toast) return undefined
    const timer = window.setTimeout(() => setToast(''), 3200)
    return () => window.clearTimeout(timer)
  }, [toast])

  const closeAccessibility = useCallback(() => setAccessSheetOpen(false), [])
  const closePause = useCallback((message) => {
    setSelectedApp(null)
    setToast(message)
  }, [])

  const navigate = (tab) => {
    setActiveTab(tab)
    window.requestAnimationFrame(() => document.getElementById('main-content')?.focus())
  }

  const openSystemAccessibility = () => {
    if (nativeBridgeAvailable) window.AndroidBridge.openAccessibilitySettings()
    else setToast('Install the Android build to enable app detection')
  }

  const finishPause = (continued) => {
    const appName = selectedApp?.name
    setSelectedApp(null)
    setToast(continued ? `${appName} would open now` : `Nice choice — you reclaimed this moment`)
  }

  return (
    <div className="device-stage">
      <a className="skip-link" href="#main-content">Skip to main content</a>
      <div className="app-shell" inert={selectedApp || accessSheetOpen ? true : undefined} aria-hidden={selectedApp || accessSheetOpen ? 'true' : undefined}>
        <StatusBar />
        <div className="page-scroll">
          {activeTab === 'home' && <Home apps={apps} enabledApps={enabledApps} onStartPause={setSelectedApp} onNavigate={navigate} onOpenAccessibility={() => setAccessSheetOpen(true)} nativeState={nativeState} onOpenSystemAccessibility={openSystemAccessibility} />}
          {activeTab === 'insights' && <Insights apps={apps} />}
          {activeTab === 'apps' && <AppsPage apps={apps} enabledApps={enabledApps} setEnabledApps={setEnabledApps} onStartPause={setSelectedApp} onToast={setToast} />}
          {activeTab === 'settings' && <Settings access={access} setAccess={setAccess} pauseLength={pauseLength} setPauseLength={setPauseLength} onOpenAccessibility={() => setAccessSheetOpen(true)} onToast={setToast} nativeState={nativeState} onOpenSystemAccessibility={openSystemAccessibility} />}
        </div>
        <BottomNav active={activeTab} onChange={navigate} />
        <div className="gesture-bar" aria-hidden="true"><span /></div>
      </div>

      <AccessibilitySheet open={accessSheetOpen} onClose={closeAccessibility} access={access} setAccess={setAccess} />
      {selectedApp && <PauseIntervention app={selectedApp} duration={pauseLength} access={access} onClose={closePause} onComplete={finishPause} />}
      <div className={`toast ${toast ? 'show' : ''}`} role="status" aria-live="polite"><Icon name="check" size={17} /> {toast}</div>
    </div>
  )
}

createRoot(document.getElementById('root')).render(<App />)
