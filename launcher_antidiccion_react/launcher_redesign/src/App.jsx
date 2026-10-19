import React, { useState } from "react";
import {
  Home, ChartNoAxesColumn, Users, Settings, CalendarDays, ChevronRight, ChevronLeft,
  Bell, Moon, Timer, ShieldCheck, Sparkles, Plus, Smartphone, Search, Camera,
  Chrome, Clock3, Contact, HardDrive, Folder, Youtube, Focus, Trash2,
  Link2, Copy, Check, Flame, Trophy, TrendingDown, CircleHelp, CheckCircle2,
  ListTodo, Target, ArrowUpRight, RotateCcw, X, Send, Zap, LockKeyhole, Menu
} from "lucide-react";
import "./styles.css";

const DAYS = ["Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];
const INITIAL_APPS = [
  { id: "youtube", name: "YouTube", glyph: "▶", className: "youtube", category: "Social", minutes: 8, limit: 20 },
  { id: "calendar", name: "Calendario", Icon: CalendarDays, className: "google", category: "Productividad", minutes: 3 },
  { id: "camera", name: "Cámara", Icon: Camera, className: "sky", category: "Herramientas", minutes: 2 },
  { id: "chrome", name: "Chrome", Icon: Chrome, className: "chrome", category: "Navegación", minutes: 5, limit: 30 },
  { id: "clock", name: "Reloj", Icon: Clock3, className: "violet", category: "Herramientas", minutes: 1 },
  { id: "contacts", name: "Contactos", Icon: Contact, className: "sky", category: "Comunicación", minutes: 0 },
  { id: "drive", name: "Drive", Icon: HardDrive, className: "green", category: "Productividad", minutes: 4 },
  { id: "files", name: "Archivos", Icon: Folder, className: "sky", category: "Herramientas", minutes: 1 },
  { id: "gemini", name: "Gemini", glyph: "✦", className: "gemini", category: "Productividad", minutes: 4 },
];

const NAV = [
  { id: "inicio", label: "Inicio", Icon: Home },
  { id: "uso", label: "Uso", Icon: ChartNoAxesColumn },
  { id: "amigos", label: "Amigos", Icon: Users },
  { id: "calendario", label: "Calendario", Icon: CalendarDays },
  { id: "ajustes", label: "Ajustes", Icon: Settings },
];

function AppIcon({ app, size = "normal" }) {
  const Icon = app.Icon;
  return <div className={`app-icon ${app.className} ${size === "large" ? "large" : ""}`}>
    {Icon ? <Icon size={size === "large" ? 25 : 21} strokeWidth={2.3} /> : <span>{app.glyph}</span>}
  </div>;
}
function Switch({ checked, onChange }) {
  return <button type="button" role="switch" aria-checked={checked} aria-label={checked ? "Desactivar" : "Activar"}
    onClick={() => onChange(!checked)} className={`switch ${checked ? "checked" : ""}`}><span /></button>;
}
function SectionHeading({ title, action, onClick }) {
  return <div className="section-heading"><h2>{title}</h2>{action && <button className="text-button" onClick={onClick}>{action}<ChevronRight size={15}/></button>}</div>;
}
function Header({ eyebrow, title, subtitle, extra }) {
  return <header className="screen-header"><div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1>{subtitle && <p>{subtitle}</p>}</div>{extra}</header>;
}
function HomeScreen({ openTab, apps, showAll, setShowAll, onSelectApp }) {
  return <>
    <Header eyebrow="TU ESPACIO DIGITAL" title={<>Hola, <span className="mint">¡bienvenido!</span> ✨</>} subtitle="Un día más para usar tu tiempo con intención."
      extra={<div className="header-action"><Sparkles size={19}/></div>} />
    <div className="hero-panel">
      <div className="hero-orb" /><div className="hero-content">
        <div className="hero-tag"><Zap size={13} fill="currentColor"/> ENFOQUE DEL DÍA</div>
        <p>Vas por buen camino</p><strong>30 <small>min</small></strong>
        <span>de uso registrado hoy</span>
        <button onClick={() => openTab("uso")} className="hero-link">Ver mi actividad <ArrowUpRight size={16}/></button>
      </div>
      <div className="hero-symbol"><Target size={88} strokeWidth={1.3}/></div>
    </div>
    <div className="stat-pair">
      <div className="mini-stat"><div className="stat-icon mint-bg"><TrendingDown size={19}/></div><span>Menos distracciones</span><strong>+12%</strong><small>vs. semana pasada</small></div>
      <div className="mini-stat"><div className="stat-icon violet-bg"><Flame size={19}/></div><span>Racha actual</span><strong>3 días</strong><small>¡Seguí así!</small></div>
    </div>
    <SectionHeading title="Tus favoritos" action={showAll ? "Ver menos" : "Ver todos"} onClick={() => setShowAll(!showAll)}/>
    <div className="apps-grid card-surface">
      {(showAll ? apps : [apps[0], apps[1], apps[3], apps[6]]).map(app => <button key={app.id} className="app-tile" onClick={() => onSelectApp(app)}><AppIcon app={app} size="large"/><span>{app.name}</span></button>)}
    </div>
    <div className="tip-card"><div className="tip-symbol"><Focus size={21}/></div><div><strong>Pequeños pasos, grandes cambios</strong><p>Probá activar un límite para las apps que más usás.</p></div><button aria-label="Ir a ajustes" onClick={() => openTab("ajustes")}><ChevronRight size={18}/></button></div>
  </>;
}
function UsageScreen({ apps, onSelectApp }) {
  const bars = [54, 32, 65, 44, 78, 26, 38];
  return <>
    <Header eyebrow="TU BIENESTAR DIGITAL" title="Tu actividad" subtitle="Conocé mejor tus hábitos digitales."/>
    <div className="usage-total card-surface"><div className="row-between"><span className="muted">Tiempo de pantalla hoy</span><div className="delta"><TrendingDown size={13}/> -18%</div></div><div className="total-number">30 <span>minutos</span></div><p>30 minutos más que ayer · Datos de ejemplo</p><div className="progress-track"><div style={{width:"25%"}}/></div><div className="row-between tiny"><span>30 min usados</span><span>Objetivo: 2 h</span></div></div>
    <SectionHeading title="Resumen semanal" action="Esta semana"/>
    <div className="chart-card card-surface"><div className="chart-top"><div><span className="muted">Promedio diario</span><strong>42 min</strong></div><span className="tiny">Últimos 7 días</span></div><div className="bar-chart">{bars.map((height, i) => <div key={i} className="bar-column"><div className="bar-track"><div className={`bar-fill ${i === 6 ? "today" : ""}`} style={{height:`${height}%`}}/></div><span>{["M","J","V","S","D","L","M"][i]}</span></div>)}</div></div>
    <SectionHeading title="Uso por aplicación" action="Ver detalles" onClick={() => onSelectApp(apps[0])}/>
    <div className="app-usage-list card-surface">{[...apps].sort((a,b)=>b.minutes-a.minutes).slice(0,5).map(app => <button className="usage-app-row" key={app.id} onClick={()=>onSelectApp(app)}><AppIcon app={app}/><div className="usage-app-main"><div className="row-between"><strong>{app.name}</strong><span>{app.minutes} min</span></div><div className="progress-track slim"><div style={{width:`${app.minutes / 10 * 100}%`}}/></div></div><ChevronRight size={17} className="subtle-icon"/></button>)}</div>
    <p className="disclaimer">Los números son demostrativos. Conectá las estadísticas reales desde tu aplicación nativa.</p>
  </>;
}
function FriendsScreen({ alias, setAlias, invite, setInvite, toast }) {
  const [joined, setJoined] = useState(false);
  const [savedAlias, setSavedAlias] = useState("");
  const inviteCode = "FOCUS-7K2Q";
  return <>
    <Header eyebrow="CRECEMOS JUNTOS" title="Amigos y retos" subtitle="Los buenos hábitos se comparten."/>
    <div className="challenge-card"><div className="challenge-illustration"><Trophy size={52}/></div><span className="hero-tag">DESAFÍO SEMANAL</span><h2>Menos pantalla.<br/>Más vida real.</h2><p>Competí de forma saludable y celebrá cada progreso.</p><span className="challenge-meta"><Flame size={15}/> Nueva semana, nuevas metas</span></div>
    <SectionHeading title="Ranking de amigos" action="Actualizar" onClick={() => toast("El ranking está actualizado (modo demo).")}/>
    <div className="empty-ranking card-surface"><div className="empty-icon"><Users size={28}/></div><strong>{joined ? "¡Ya estás en un grupo!" : "Tu grupo te espera"}</strong><p>{joined ? "El ranking aparecerá cuando se sincronicen los resultados." : "Invitá a tus amigos para motivarse y sumar logros juntos."}</p></div>
    <SectionHeading title="Unite a un grupo"/>
    <form className="form-card card-surface" onSubmit={e=>{e.preventDefault();if(!invite.trim()) return;setJoined(true);toast("Invitación registrada (demo).");}}>
      <label htmlFor="invite">Código de invitación</label><div className="input-wrap"><Link2 size={18}/><input id="invite" value={invite} onChange={e=>setInvite(e.target.value)} placeholder="Ej. FOCUS-1234"/></div>
      <button className="primary-button" disabled={!invite.trim()} type="submit">Unirme al grupo <ChevronRight size={17}/></button>
    </form>
    <SectionHeading title="Tu identidad"/>
    <div className="form-card card-surface"><label htmlFor="alias">Alias público</label><div className="input-wrap"><Users size={17}/><input id="alias" value={alias} maxLength={20} onChange={e=>setAlias(e.target.value)} placeholder="Tu apodo (nunca tu nombre real)"/></div><button className="secondary-button" disabled={!alias.trim()} onClick={()=>{setSavedAlias(alias);toast("Alias guardado (demo).")}}>{savedAlias ? `Guardado: ${savedAlias}` : "Guardar alias"}</button><div className="divider-line"/><div className="row-between"><div><strong>Tu código para invitar</strong><p className="muted tiny">{inviteCode}</p></div><button className="icon-text-button" onClick={async()=>{try{await navigator.clipboard.writeText(inviteCode);toast("Código copiado.");}catch {toast(`Código: ${inviteCode}`);}}}><Copy size={17}/> Copiar</button></div></div>
  </>;
}
function CalendarScreen({ tasks, setTasks, toast }) {
  const today = new Date();
  const [selectedDate, setSelectedDate] = useState(today.getDate());
  const [newTask, setNewTask] = useState("");
  const [adding, setAdding] = useState(false);
  const weekStart = new Date(today);
  weekStart.setDate(today.getDate() - today.getDay());
  const week = Array.from({length:7},(_,i)=>{const d = new Date(weekStart);d.setDate(weekStart.getDate()+i);return {day:DAYS[i],date:d.getDate(),key:d.toDateString()};});
  const [selectedKey,setSelectedKey]=useState(today.toDateString());
  const dayTasks=tasks.filter(t=>t.date===selectedKey);
  return <>
    <Header eyebrow="PLANIFICÁ CON INTENCIÓN" title="Calendario" subtitle="Hacé espacio para lo que importa." extra={<div className="header-action"><CalendarDays size={19}/></div>}/>
    <div className="calendar-card card-surface"><div className="row-between"><strong>{today.toLocaleDateString("es-AR",{month:"long",year:"numeric"})}</strong><span className="tiny muted">Semana actual</span></div><div className="week-picker">{week.map(d=><button key={d.key} className={`day-chip ${selectedKey===d.key?"selected":""}`} onClick={()=>{setSelectedKey(d.key);setSelectedDate(d.date)}}><span>{d.day}</span><strong>{d.date}</strong>{dayTasks.length>0 && selectedKey===d.key && <i/>}</button>)}</div></div>
    <div className="calendar-highlight"><div className="stat-icon mint-bg"><Target size={22}/></div><div><strong>Tu tiempo, tus prioridades</strong><p>Planificá una actividad lejos de la pantalla.</p></div></div>
    <SectionHeading title={`Tareas del ${selectedDate}`} action="Agregar" onClick={()=>setAdding(!adding)}/>
    {adding && <form className="task-form card-surface" onSubmit={e=>{e.preventDefault();if(!newTask.trim())return;setTasks([...tasks,{id:Date.now(),date:selectedKey,text:newTask.trim(),done:false}]);setNewTask("");setAdding(false);toast("Tarea agregada.")}}><input autoFocus placeholder="Ej. Salir a caminar 20 minutos" value={newTask} onChange={e=>setNewTask(e.target.value)} maxLength={80}/><button type="submit" disabled={!newTask.trim()}><Plus size={20}/></button></form>}
    {dayTasks.length ? <div className="tasks-list card-surface">{dayTasks.map(t=><button key={t.id} className="task-row" onClick={()=>setTasks(tasks.map(x=>x.id===t.id?{...x,done:!x.done}:x))}><CheckCircle2 size={21} className={t.done?"task-done":""}/><span className={t.done?"completed":""}>{t.text}</span></button>)}</div> : <div className="empty-tasks"><div className="empty-tasks-icon"><ListTodo size={32}/></div><h3>Todo por crear</h3><p>Todavía no tenés tareas para este día. ¿Empezamos con una?</p><button className="secondary-button" onClick={()=>setAdding(true)}><Plus size={17}/> Crear tarea</button></div>}
  </>;
}
function SettingsScreen({ settings, setSettings, toast, limits, setLimits }) {
  const toggle=(key)=>setSettings({...settings,[key]:!settings[key]});
  const [expanded, setExpanded] = useState(false);
  return <>
    <Header eyebrow="A TU MANERA" title="Ajustes" subtitle="Personalizá tu experiencia."/>
    <SectionHeading title="Preferencias"/>
    <div className="settings-card card-surface">
      <div className="setting-row"><div className="setting-icon sky-bg"><Bell size={20}/></div><div className="setting-label"><strong>Notificaciones</strong><span>Recibí novedades importantes</span></div><Switch checked={settings.notifications} onChange={()=>toggle("notifications")}/></div>
      <div className="setting-row"><div className="setting-icon violet-bg"><Clock3 size={20}/></div><div className="setting-label"><strong>Recordatorios</strong><span>No pierdas de vista tus objetivos</span></div><Switch checked={settings.reminders} onChange={()=>toggle("reminders")}/></div>
      <div className="setting-row"><div className="setting-icon mint-bg"><Moon size={20}/></div><div className="setting-label"><strong>Tema oscuro</strong><span>Una experiencia más cómoda</span></div><Switch checked={settings.darkMode} onChange={()=>toggle("darkMode")}/></div>
    </div>
    <SectionHeading title="Bienestar digital"/>
    <div className="settings-card card-surface">
      <button className="setting-row setting-link" onClick={()=>setExpanded(!expanded)}><div className="setting-icon rose-bg"><Timer size={20}/></div><div className="setting-label"><strong>Límites por aplicación</strong><span>Elegí cuánto tiempo dedicar</span></div><ChevronRight size={18} className={expanded?"rotate":""}/></button>
      {expanded && <div className="limits-editor">{Object.entries(limits).map(([key,value])=><div key={key} className="limit-row"><span>{key==="youtube"?"YouTube":"Chrome"}</span><select value={value} onChange={e=>setLimits({...limits,[key]:Number(e.target.value)})}><option value={0}>Sin límite</option><option value={15}>15 minutos</option><option value={30}>30 minutos</option><option value={60}>1 hora</option><option value={120}>2 horas</option></select></div>)}<p className="tiny muted">Estos ajustes son una demo visual. La aplicación nativa debe aplicar los límites.</p></div>}
      <button className="setting-row setting-link" onClick={()=>toast("Configurar modo Focus: conectar con lógica nativa.")}><div className="setting-icon mint-bg"><Focus size={20}/></div><div className="setting-label"><strong>Modo Focus</strong><span>Reducí las distracciones</span></div><ChevronRight size={18}/></button>
      <button className="setting-row setting-link" onClick={()=>toast("Abrir permisos del sistema: pendiente de integración.")}><div className="setting-icon sky-bg"><ShieldCheck size={20}/></div><div className="setting-label"><strong>Permisos y accesos</strong><span>Gestioná la privacidad</span></div><ChevronRight size={18}/></button>
    </div>
    <SectionHeading title="Tu cuenta"/>
    <div className="settings-card card-surface"><button className="setting-row setting-link danger" onClick={()=>{if(window.confirm("¿Querés borrar los datos locales de esta demo?")){localStorage.removeItem("focus-redesign-v1");window.location.reload()}}}><div className="setting-icon rose-bg"><Trash2 size={20}/></div><div className="setting-label"><strong>Borrar mis datos</strong><span>Eliminá la información guardada</span></div><ChevronRight size={18}/></button></div>
    <div className="version">Launcher Anti-Adicción · Concepto visual v1.0</div>
  </>;
}
function AppDetail({ app, onClose, limits, setLimits, toast }) {
  if(!app)return null;
  const limit=limits[app.id] || 0;
  return <div className="modal-backdrop" onClick={onClose}><section className="bottom-sheet" role="dialog" aria-modal="true" aria-label={`Detalles de ${app.name}`} onClick={e=>e.stopPropagation()}><div className="sheet-grab"/><button className="sheet-close" onClick={onClose} aria-label="Cerrar"><X size={19}/></button><div className="sheet-head"><AppIcon app={app} size="large"/><div><h2>{app.name}</h2><p className="muted">{app.category}</p></div></div><div className="sheet-stats"><div><span>Uso de hoy</span><strong>{app.minutes} min</strong></div><div><span>Límite diario</span><strong>{limit?`${limit} min`:"Sin límite"}</strong></div></div><label className="sheet-label" htmlFor="limit">Establecer límite diario</label><select id="limit" value={limit} onChange={e=>setLimits({...limits,[app.id]:Number(e.target.value)})}><option value={0}>Sin límite</option><option value={15}>15 minutos</option><option value={30}>30 minutos</option><option value={60}>1 hora</option><option value={120}>2 horas</option></select><button className="primary-button" onClick={()=>{toast("Preferencia guardada (demo).");onClose()}}>Guardar preferencia <Check size={17}/></button><p className="tiny muted sheet-note">Prototipo: no abre ni restringe aplicaciones reales.</p></section></div>;
}
export default function App() {
  const [tab,setTab]=useState("inicio");
  const [showAll,setShowAll]=useState(false);
  const [appDetail,setAppDetail]=useState(null);
  const [toastMessage,setToastMessage]=useState("");
  const [alias,setAlias]=useState("");
  const [invite,setInvite]=useState("");
  const [tasks,setTasks]=useState([]);
  const [settings,setSettings]=useState({notifications:false,reminders:false,darkMode:true});
  const [limits,setLimits]=useState({youtube:20,chrome:30});
  const openTab=(t)=>{setTab(t);window.scrollTo({top:0,behavior:"smooth"})};
  const toast=(message)=>{setToastMessage(message);window.setTimeout(()=>setToastMessage(""),2800)};
  return <div className={`app-shell ${settings.darkMode?"dark":"light"}`}><div className="phone-app">
    <main className="screen" key={tab}>
      {tab==="inicio"&&<HomeScreen apps={INITIAL_APPS} openTab={openTab} showAll={showAll} setShowAll={setShowAll} onSelectApp={setAppDetail}/>}
      {tab==="uso"&&<UsageScreen apps={INITIAL_APPS} onSelectApp={setAppDetail}/>}
      {tab==="amigos"&&<FriendsScreen alias={alias} setAlias={setAlias} invite={invite} setInvite={setInvite} toast={toast}/>}
      {tab==="calendario"&&<CalendarScreen tasks={tasks} setTasks={setTasks} toast={toast}/>}
      {tab==="ajustes"&&<SettingsScreen settings={settings} setSettings={setSettings} limits={limits} setLimits={setLimits} toast={toast}/>}
    </main>
    <nav className="bottom-nav" aria-label="Navegación principal">{NAV.map(({id,label,Icon})=><button key={id} aria-current={tab===id?"page":undefined} onClick={()=>openTab(id)} className={tab===id?"active":""}><span className="nav-icon"><Icon size={21} strokeWidth={tab===id?2.5:1.9}/></span><span className="nav-label">{label}</span></button>)}</nav>
    {appDetail&&<AppDetail app={appDetail} onClose={()=>setAppDetail(null)} limits={limits} setLimits={setLimits} toast={toast}/>}
    {toastMessage&&<div role="status" className="toast"><CheckCircle2 size={17}/>{toastMessage}</div>}
  </div></div>;
}
