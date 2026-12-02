import { useEffect, useMemo, useState } from "react";
import {
  Activity, AlertTriangle, ArrowDownRight, ArrowUpRight, BadgeCheck,
  BellRing, Building2, Check, ChevronDown, CircleDollarSign, ClipboardList,
  Droplet, LayoutDashboard, LogOut, Menu, Plus, Search, Settings,
  ShieldCheck, Trash2, Users, X
} from "lucide-react";
import {
  addDoc, collection, deleteDoc, doc, getDoc, onSnapshot, query, serverTimestamp,
  setDoc, updateDoc, where
} from "firebase/firestore";
import {
  onAuthStateChanged, signInWithEmailAndPassword, signOut, updateProfile
} from "firebase/auth";
import { httpsCallable } from "firebase/functions";
import { auth, configMissing, db, functions } from "./firebase";

const navigation = [
  { label: "Overview", icon: LayoutDashboard },
  { label: "Donors", icon: Users },
  { label: "Blood Requests", icon: Droplet },
  { label: "Hospitals", icon: Building2 },
  { label: "Reports", icon: ClipboardList },
  { label: "Settings", icon: Settings }
];
const bloodGroups = ["A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"];
const requestStatuses = ["open", "fulfilled", "closed", "cancelled"];

function valueDate(value) {
  if (!value) return null;
  if (typeof value.toDate === "function") return value.toDate();
  const parsed = value instanceof Date ? value : new Date(Number(value) || value);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
}

function formatDate(value, options = { dateStyle: "medium" }) {
  const date = valueDate(value);
  return date ? new Intl.DateTimeFormat(undefined, options).format(date) : "—";
}

function sortedRecent(values, field) {
  return [...values].sort((a, b) =>
    (valueDate(b[field])?.getTime() || 0) - (valueDate(a[field])?.getTime() || 0));
}

function App() {
  const [user, setUser] = useState(null);
  const [adminProfile, setAdminProfile] = useState(null);
  const [authState, setAuthState] = useState("checking");
  const [loginError, setLoginError] = useState("");
  const [donors, setDonors] = useState([]);
  const [users, setUsers] = useState([]);
  const [requests, setRequests] = useState([]);
  const [hospitals, setHospitals] = useState([]);
  const [donations, setDonations] = useState([]);
  const [settings, setSettings] = useState({});
  const [page, setPage] = useState("Overview");
  const [search, setSearch] = useState("");
  const [toast, setToast] = useState(null);
  const [modal, setModal] = useState(null);
  const [busy, setBusy] = useState(false);
  const [sidebarOpen, setSidebarOpen] = useState(false);

  useEffect(() => {
    if (configMissing) {
      setAuthState("configuration");
      return undefined;
    }
    return onAuthStateChanged(auth, async currentUser => {
      setUser(currentUser);
      setAdminProfile(null);
      if (!currentUser) {
        setAuthState("signedOut");
        return;
      }
      setLoginError("");
      try {
        const profile = await getDoc(doc(db, "users", currentUser.uid));
        if (!profile.exists() || profile.data().role !== "admin") {
          setLoginError("This account does not have the administrator role.");
          await signOut(auth);
          setAuthState("signedOut");
          return;
        }
        setAdminProfile({ uid: currentUser.uid, ...profile.data() });
        setAuthState("ready");
      } catch (error) {
        setLoginError(error.message);
        await signOut(auth);
        setAuthState("signedOut");
      }
    });
  }, []);

  useEffect(() => {
    if (authState !== "ready") return undefined;
    const reportError = error => setToast({ kind: "error", message: error.message });
    const subscriptions = [
      onSnapshot(collection(db, "donors"), snapshot =>
        setDonors(snapshot.docs.map(item => ({ id: item.id, ...item.data() }))), reportError),
      onSnapshot(query(collection(db, "users"), where("role", "==", "donor")), snapshot =>
        setUsers(snapshot.docs.map(item => ({ id: item.id, ...item.data() }))), reportError),
      onSnapshot(collection(db, "bloodRequests"), snapshot =>
        setRequests(snapshot.docs.map(item => ({ id: item.id, ...item.data() }))), reportError),
      onSnapshot(collection(db, "hospitals"), snapshot =>
        setHospitals(snapshot.docs.map(item => ({ id: item.id, ...item.data() }))), reportError),
      onSnapshot(collection(db, "donations"), snapshot =>
        setDonations(snapshot.docs.map(item => ({ id: item.id, ...item.data() }))), reportError),
      onSnapshot(doc(db, "settings", "app"), snapshot =>
        setSettings(snapshot.exists() ? snapshot.data() : {}), reportError)
    ];
    return () => subscriptions.forEach(unsubscribe => unsubscribe());
  }, [authState]);

  useEffect(() => {
    if (!toast) return undefined;
    const timer = window.setTimeout(() => setToast(null), 4200);
    return () => window.clearTimeout(timer);
  }, [toast]);

  const donorRows = useMemo(() => {
    const accounts = new Map(users.map(item => [item.id, item]));
    return donors.map(donor => {
      const account = accounts.get(donor.id) || {};
      return {
        ...donor,
        email: account.email || "",
        phone: account.phone || "",
        accountStatus: account.accountStatus || "active",
        registeredAt: account.createdAt || donor.createdAt
      };
    });
  }, [donors, users]);

  const goTo = name => {
    setPage(name);
    setSearch("");
    setSidebarOpen(false);
  };

  const notify = (kind, message) => setToast({ kind, message });

  const callAdmin = async (name, payload) => {
    setBusy(true);
    try {
      await httpsCallable(functions, name)(payload);
      notify("success", "Changes saved successfully.");
    } catch (error) {
      notify("error", error.message);
      return false;
    } finally {
      setBusy(false);
    }
  };

  const requestConfirmation = async (message, action) => {
    if (!window.confirm(message)) return;
    try {
      await action();
    } catch (error) {
      notify("error", error.message);
    }
  };

  if (authState === "configuration") return <SetupRequired />;
  if (authState === "checking") {
    return <div className="loading-screen"><div className="loader" />Checking admin access…</div>;
  }
  if (authState !== "ready") {
    return (
      <Login
        error={loginError}
        onLogin={async (email, password) => {
          setBusy(true);
          setLoginError("");
          try {
            await signInWithEmailAndPassword(auth, email, password);
          } catch (error) {
            setLoginError(error.message);
          } finally {
            setBusy(false);
          }
        }}
        busy={busy}
      />
    );
  }

  const currentUser = adminProfile || { name: user.displayName || user.email };
  const pageContent = (() => {
    switch (page) {
      case "Donors":
        return <DonorsPage donors={donorRows} search={search}
          onView={donor => setModal({ type: "donor", donor })}
          onAction={(action, donor) => action === "delete"
            ? requestConfirmation(`Permanently delete ${donor.name || donor.id}'s account? This cannot be undone.`, () =>
              callAdmin("deleteDonor", { donorUid: donor.id }))
            : action === "suspend"
              ? requestConfirmation(`Suspend ${donor.name || donor.id}? They will no longer be able to sign in or appear in donor searches.`, () =>
                callAdmin("setDonorStatus", { donorUid: donor.id, action }))
              : callAdmin("setDonorStatus", { donorUid: donor.id, action })} />;
      case "Blood Requests":
        return <RequestsPage requests={requests} search={search}
          onReview={request => setModal({ type: "request", request })}
          onAction={(action, request) => action === "approve"
            ? callAdmin("approveRequest", { requestId: request.id })
            : requestConfirmation(
              `Mark this request ${action}? This will update its status for seekers and donors.`,
              () => callAdmin("updateRequestStatusAsAdmin", {
                requestId: request.id, status: action
              }))} />;
      case "Hospitals":
        return <HospitalsPage hospitals={hospitals} search={search}
          onAdd={() => setModal({ type: "hospital", hospital: null })}
          onView={hospital => setModal({ type: "hospital-details", hospital })}
          onEdit={hospital => setModal({ type: "hospital", hospital })}
          onDelete={hospital => requestConfirmation(
            `Delete ${hospital.name || "this hospital"}? This cannot be undone.`,
            async () => {
              await deleteDoc(doc(db, "hospitals", hospital.id));
              notify("success", "Hospital deleted.");
            })} />;
      case "Reports":
        return <ReportsPage donors={donorRows} requests={requests}
          donations={donations} />;
      case "Settings":
        return <SettingsPage profile={currentUser} user={user} settings={settings}
          onSaveProfile={async name => {
            try {
              await updateDoc(doc(db, "users", user.uid), { name, updatedAt: serverTimestamp() });
              await updateProfile(user, { displayName: name });
              setAdminProfile(profile => ({ ...profile, name }));
              notify("success", "Profile updated.");
            } catch (error) {
              notify("error", error.message);
            }
          }}
          onSaveSettings={async updates => {
            try {
              await setDoc(doc(db, "settings", "app"), {
                ...updates, updatedAt: serverTimestamp()
              }, { merge: true });
              notify("success", "Application settings updated.");
            } catch (error) {
              notify("error", error.message);
            }
          }} />;
      default:
        return <OverviewPage donors={donorRows} requests={requests}
          donations={donations} onDonors={() => goTo("Donors")}
          onRequests={() => goTo("Blood Requests")} />;
    }
  })();

  const searchEnabled = ["Donors", "Blood Requests", "Hospitals"].includes(page);
  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? "sidebar-open" : ""}`}>
        <div className="brand">
          <div className="brand-mark"><Droplet size={23} fill="currentColor" /></div>
          <div><strong>LifeLink</strong><span>ADMIN CONSOLE</span></div>
        </div>
        <div className="sidebar-caption">WORKSPACE</div>
        <nav className="side-nav">
          {navigation.map(({ label, icon: Icon }) => (
            <button key={label} className={page === label ? "nav-item active" : "nav-item"}
              onClick={() => goTo(label)}>
              <Icon size={18} strokeWidth={1.9} /><span>{label}</span>
              {label === "Blood Requests" && requests.filter(item => item.status === "open").length > 0
                && <span className="nav-count">{requests.filter(item => item.status === "open").length}</span>}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="sidebar-help">
            <div className="help-icon"><ShieldCheck size={18} /></div>
            <div><strong>Administrator</strong><span>Secure workspace</span></div>
          </div>
          <button className="nav-item logout" onClick={async () => {
            try { await signOut(auth); } catch (error) { notify("error", error.message); }
          }}><LogOut size={18} /><span>Log out</span></button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <button className="mobile-menu" aria-label="Toggle navigation"
            onClick={() => setSidebarOpen(value => !value)}><Menu size={21} /></button>
          <div className="breadcrumb"><span>LifeLink</span><span className="crumb-slash">/</span><strong>{page}</strong></div>
          <div className="topbar-right">
            {searchEnabled && <label className="global-search">
              <Search size={16} />
              <input value={search} onChange={event => setSearch(event.target.value)}
                placeholder={`Search ${page.toLowerCase()}…`} />
              <kbd>⌘ K</kbd>
            </label>}
            <div className="top-divider" />
            <button className="top-profile" onClick={() => goTo("Settings")}>
              <span className="avatar">{(currentUser.name || user.email || "A").slice(0, 1).toUpperCase()}</span>
              <span className="profile-names"><strong>{currentUser.name || "Administrator"}</strong><small>Administrator</small></span>
              <ChevronDown size={15} />
            </button>
          </div>
        </header>
        <div className="page-wrap">{pageContent}</div>
      </main>

      {toast && <div className={`toast toast-${toast.kind}`}>
        {toast.kind === "error" ? <AlertTriangle size={18} /> : <Check size={18} />}
        <span>{toast.message}</span>
        <button aria-label="Dismiss" onClick={() => setToast(null)}><X size={16} /></button>
      </div>}
      {modal?.type === "donor" && <DonorModal donor={modal.donor} onClose={() => setModal(null)} />}
      {modal?.type === "request" && <RequestModal request={modal.request} onClose={() => setModal(null)} />}
      {modal?.type === "hospital-details" && <HospitalDetailsModal
        hospital={modal.hospital} onClose={() => setModal(null)} />}
      {modal?.type === "hospital" && <HospitalModal hospital={modal.hospital}
        onClose={() => setModal(null)} onSave={async values => {
          try {
            if (modal.hospital) {
              await updateDoc(doc(db, "hospitals", modal.hospital.id), {
                ...values, updatedAt: serverTimestamp()
              });
            } else {
              await addDoc(collection(db, "hospitals"), {
                ...values, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
              });
            }
            setModal(null);
            notify("success", modal.hospital ? "Hospital updated." : "Hospital added.");
          } catch (error) {
            notify("error", error.message);
          }
        }} />}
    </div>
  );
}

function Login({ error, onLogin, busy }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="brand auth-brand">
          <div className="brand-mark"><Droplet size={23} fill="currentColor" /></div>
          <div><strong>LifeLink</strong><span>ADMIN CONSOLE</span></div>
        </div>
        <div className="auth-heading"><span className="eyebrow">WELCOME BACK</span>
          <h1>Sign in to your workspace</h1>
          <p>Use your administrator account to continue.</p></div>
        <form onSubmit={event => {
          event.preventDefault();
          onLogin(email.trim(), password);
        }}>
          <label>Email address<input type="email" autoComplete="username" required
            value={email} onChange={event => setEmail(event.target.value)} /></label>
          <label>Password<input type="password" autoComplete="current-password" required
            value={password} onChange={event => setPassword(event.target.value)} /></label>
          {error && <div className="form-error"><AlertTriangle size={16} />{error}</div>}
          <button className="button button-primary full-button" disabled={busy}>
            {busy ? "Signing in…" : "Sign in"}
          </button>
        </form>
        <p className="auth-footnote"><ShieldCheck size={15} /> Access is restricted to admin accounts.</p>
      </div>
    </div>
  );
}

function SetupRequired() {
  return <div className="auth-page"><div className="auth-card setup-card">
    <div className="brand auth-brand"><div className="brand-mark"><Droplet size={23} fill="currentColor" /></div>
      <div><strong>LifeLink</strong><span>ADMIN CONSOLE</span></div></div>
    <div className="auth-heading"><span className="eyebrow">SETUP REQUIRED</span>
      <h1>Connect your Firebase web app</h1>
      <p>Register a Web App in Firebase Console, copy its configuration into
        <code> admin-web/.env.local</code>, then restart the dashboard.</p></div>
    <div className="setup-note">Start from <code>admin-web/.env.example</code>. Do not commit the local environment file.</div>
  </div></div>;
}

function OverviewPage({ donors, requests, donations, onDonors, onRequests }) {
  const available = donors.filter(donor => donor.isAvailable && donor.isVerified
    && donor.accountStatus !== "suspended").length;
  const openRequests = requests.filter(request => request.status === "open");
  const pendingRequests = requests.filter(request => request.status === "open"
    && request.reviewStatus !== "approved");
  const recentDonors = sortedRecent(donors, "registeredAt").slice(0, 5);
  const recentRequests = sortedRecent(requests, "createdAt").slice(0, 5);
  const groups = bloodGroups.map(group => ({
    label: group, value: donors.filter(donor => donor.bloodGroup === group).length
  }));
  const statuses = [
    { label: "Open", value: requests.filter(item => item.status === "open").length, color: "red" },
    { label: "Fulfilled", value: requests.filter(item => item.status === "fulfilled").length, color: "green" },
    { label: "Closed", value: requests.filter(item => ["closed", "cancelled"].includes(item.status)).length, color: "slate" }
  ];
  const weekAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;
  const recentDonorCount = donors.filter(donor =>
    (valueDate(donor.registeredAt)?.getTime() || 0) > weekAgo).length;
  const recentRequestCount = requests.filter(request =>
    (valueDate(request.createdAt)?.getTime() || 0) > weekAgo).length;

  return <section>
    <div className="page-heading overview-heading">
      <div><span className="eyebrow">MONITOR YOUR COMMUNITY</span><h1>Good day, admin <span>✦</span></h1>
        <p>Here’s what’s happening across your LifeLink network today.</p></div>
      <div className="overview-actions">
        <div className="date-pill"><Activity size={15} /> Live dashboard</div>
        <button className="button button-primary" onClick={onRequests}>
          <Droplet size={15} /> Review requests <ArrowUpRight size={14} />
        </button>
      </div>
    </div>
    <div className="stats-grid">
      <StatCard label="Total donors" value={donors.length} note="Registered donor profiles"
        icon={Users} tone="red" trend={`${recentDonorCount} this week`} />
      <StatCard label="Available donors" value={available} note="Verified and ready to help"
        icon={BadgeCheck} tone="green" trend="Live availability" />
      <StatCard label="Blood requests" value={requests.length} note={`${openRequests.length} currently open`}
        icon={Droplet} tone="blue" trend={`${recentRequestCount} this week`} />
      <StatCard label="Pending requests" value={pendingRequests.length} note="Awaiting admin review"
        icon={BellRing} tone="amber" trend="Needs attention" />
    </div>

    <div className="dashboard-grid">
      <div className="panel distribution-panel">
        <PanelHeading title="Blood group distribution" subtitle="Donor profiles by blood type"
          action={<button className="text-button" onClick={onDonors}>View donors <ArrowUpRight size={14} /></button>} />
        <BloodGroupChart groups={groups} />
      </div>
      <div className="panel status-panel">
        <PanelHeading title="Request status" subtitle="Current request lifecycle" />
        <div className="status-chart"><DonutChart values={statuses} />
          <div className="status-legend">{statuses.map(item => <div key={item.label}>
            <span className={`legend-dot ${item.color}`} /><span>{item.label}</span><strong>{item.value}</strong>
          </div>)}</div>
        </div>
      </div>
      <div className="panel recent-panel">
        <PanelHeading title="Recent donor registrations" subtitle="Latest community members"
          action={<button className="text-button" onClick={onDonors}>See all <ArrowUpRight size={14} /></button>} />
        <div className="recent-list">{recentDonors.length ? recentDonors.map(donor =>
          <div className="recent-row" key={donor.id}>
            <span className="mini-avatar">{(donor.name || "D").slice(0, 1).toUpperCase()}</span>
            <div className="recent-main"><strong>{donor.name || "Donor"}</strong>
              <small>{donor.district || donor.city || "District not set"} · {donor.bloodGroup || "—"}</small></div>
            <span className="recent-date">{formatDate(donor.registeredAt)}</span>
          </div>) : <EmptyState text="No donor profiles yet." />}</div>
      </div>
      <div className="panel recent-panel">
        <PanelHeading title="Recent blood requests" subtitle="Latest seeker activity"
          action={<button className="text-button" onClick={onRequests}>See all <ArrowUpRight size={14} /></button>} />
        <div className="recent-list">{recentRequests.length ? recentRequests.map(request =>
          <div className="recent-row" key={request.id}>
            <span className="group-avatar">{request.bloodGroup || "—"}</span>
            <div className="recent-main"><strong>{request.requesterName || "Patient request"}</strong>
              <small>{request.hospital || "Hospital"} · {request.city || "District"}</small></div>
            <StatusBadge status={request.status} />
          </div>) : <EmptyState text="No blood requests yet." />}</div>
      </div>
      <div className="activity-strip">
        <div className="activity-title"><span className="activity-icon"><Activity size={18} /></span>
          <div><strong>Community activity</strong><small>Last 7 days</small></div></div>
        <div className="activity-metric"><span>New donors</span><strong>{recentDonorCount}</strong></div>
        <div className="activity-metric"><span>New requests</span><strong>{recentRequestCount}</strong></div>
        <div className="activity-metric"><span>Donations logged</span><strong>{donations.filter(item =>
          (valueDate(item.date)?.getTime() || 0) > weekAgo).length}</strong></div>
      </div>
    </div>
  </section>;
}

function StatCard({ label, value, note, icon: Icon, tone, trend }) {
  return <div className="stat-card">
    <div className="stat-top"><span className={`stat-icon ${tone}`}><Icon size={19} /></span>
      <span className={`stat-trend ${tone}`}>{tone === "red" || tone === "green"
        ? <ArrowUpRight size={13} /> : tone === "amber" ? <ArrowDownRight size={13} /> : <Activity size={13} />}
        {trend}</span></div>
    <div className="stat-value">{value.toLocaleString()}</div>
    <div className="stat-label">{label}</div><div className="stat-note">{note}</div>
  </div>;
}

function PanelHeading({ title, subtitle, action }) {
  return <div className="panel-heading"><div><h2>{title}</h2><p>{subtitle}</p></div>{action}</div>;
}

function BloodGroupChart({ groups }) {
  const max = Math.max(1, ...groups.map(item => item.value));
  return <div className="blood-chart">{groups.map((item, index) =>
    <div className="blood-bar-column" key={item.label}>
      <div className="blood-bar-wrap"><span className="blood-bar-value">{item.value}</span>
        <div className={`blood-bar ${index % 2 ? "bar-light" : ""}`}
          style={{ height: `${Math.max(4, item.value / max * 100)}%` }} /></div>
      <span className="blood-bar-label">{item.label}</span>
    </div>)}</div>;
}

function DonutChart({ values }) {
  const total = values.reduce((sum, item) => sum + item.value, 0);
  let running = 0;
  const stops = values.map(item => {
    const start = total === 0 ? 0 : running / total * 100;
    running += item.value;
    const end = total === 0 ? 0 : running / total * 100;
    const color = item.color === "red" ? "#d83e49"
      : item.color === "green" ? "#30a776" : "#9ca8ba";
    return `${color} ${start}% ${end}%`;
  });
  return <div className="donut-wrap"><div className="donut" style={{
    background: total ? `conic-gradient(${stops.join(",")})` : "#e9edf3"
  }}><div className="donut-inner"><strong>{total}</strong><small>requests</small></div></div></div>;
}

function DonorsPage({ donors, search, onView, onAction }) {
  const filtered = donors.filter(donor => [
    donor.id, donor.name, donor.email, donor.bloodGroup, donor.district, donor.phone
  ].some(value => String(value || "").toLowerCase().includes(search.toLowerCase())));
  const availableCount = donors.filter(donor => donor.isAvailable && donor.isVerified
    && donor.accountStatus !== "suspended").length;
  const pendingCount = donors.filter(donor => !donor.isVerified).length;
  const suspendedCount = donors.filter(donor => donor.accountStatus === "suspended").length;
  return <section className="donor-page">
    <PageTitle eyebrow="COMMUNITY MANAGEMENT" title="Donors"
      description="Review donor profiles, verification, and account availability."
      trailing={<span className="count-pill">{donors.length} donor{donors.length === 1 ? "" : "s"}</span>} />
    <div className="donor-summary-grid">
      <div className="donor-summary-card">
        <span className="donor-summary-icon red"><Users size={18} /></span>
        <div><small>Total donors</small><strong>{donors.length.toLocaleString()}</strong>
          <span>Registered profiles</span></div>
      </div>
      <div className="donor-summary-card">
        <span className="donor-summary-icon green"><BadgeCheck size={18} /></span>
        <div><small>Available</small><strong>{availableCount.toLocaleString()}</strong>
          <span>Ready to be contacted</span></div>
      </div>
      <div className="donor-summary-card">
        <span className="donor-summary-icon amber"><AlertTriangle size={18} /></span>
        <div><small>Needs verification</small><strong>{pendingCount.toLocaleString()}</strong>
          <span>Awaiting review</span></div>
      </div>
      <div className="donor-summary-card">
        <span className="donor-summary-icon slate"><ShieldCheck size={18} /></span>
        <div><small>Suspended</small><strong>{suspendedCount.toLocaleString()}</strong>
          <span>Restricted accounts</span></div>
      </div>
    </div>
    <div className="panel table-panel donor-table-panel">
      <div className="table-top"><div><h2>Donor directory</h2><p>Private contact details are visible only to authorized admins.</p></div>
        <span className="table-total">{filtered.length} results</span></div>
      <div className="table-scroll"><table><thead><tr>
        <th>DONOR ID</th><th>NAME</th><th>EMAIL</th><th>BLOOD GROUP</th><th>DISTRICT</th>
        <th>PHONE</th><th>AVAILABILITY</th><th>VERIFICATION</th><th>ACTIONS</th>
      </tr></thead><tbody>
        {filtered.map(donor => <tr key={donor.id}>
          <td><span className="id-code">#{donor.id.slice(0, 8)}</span></td>
          <td><div className="table-person"><span className="mini-avatar">{(donor.name || "D").slice(0, 1).toUpperCase()}</span>
            <strong>{donor.name || "—"}</strong></div></td>
          <td>{donor.email || "—"}</td><td><span className="blood-chip">{donor.bloodGroup || "—"}</span></td>
          <td>{donor.district || donor.city || "—"}</td><td>{donor.phone || "—"}</td>
          <td><StatusBadge status={donor.accountStatus === "suspended" ? "suspended"
            : donor.isAvailable ? "available" : "unavailable"} /></td>
          <td><StatusBadge status={donor.isVerified ? "verified" : "pending"} /></td>
          <td><div className="row-actions">
            <button className="action-button" title="View donor" onClick={() => onView(donor)}>View</button>
            {!donor.isVerified && <button className="action-button action-verify"
              title="Verify donor" onClick={() => onAction("verify", donor)}>Verify</button>}
            {donor.accountStatus !== "suspended" && <button className="icon-action danger"
              title="Suspend donor" onClick={() => onAction("suspend", donor)}><ShieldCheck size={15} /></button>}
            <button className="icon-action danger" title="Delete donor"
              onClick={() => onAction("delete", donor)}><Trash2 size={15} /></button>
          </div></td>
        </tr>)}
      </tbody></table>
      {!filtered.length && <EmptyState text={search ? "No donors match your search." : "No donor profiles have been registered yet."} />}
      </div>
    </div>
  </section>;
}

function RequestsPage({ requests, search, onReview, onAction }) {
  const filtered = requests.filter(request => [
    request.id, request.requesterName, request.bloodGroup, request.hospital, request.city,
    request.urgency, request.status
  ].some(value => String(value || "").toLowerCase().includes(search.toLowerCase())));
  const openCount = requests.filter(request => request.status === "open").length;
  const pendingCount = requests.filter(request =>
    request.status === "open" && request.reviewStatus !== "approved").length;
  const fulfilledCount = requests.filter(request => request.status === "fulfilled").length;
  const urgentCount = requests.filter(request => request.status === "open"
    && ["urgent", "emergency"].includes(String(request.urgency || "").toLowerCase())).length;

  return <section className="admin-requests-page">
    <PageTitle eyebrow="REQUEST OPERATIONS" title="Blood requests"
      description="Review requests and keep seekers and donors up to date."
      trailing={<span className="count-pill">{openCount} open</span>} />
    <div className="request-summary-grid">
      <div className="request-summary-card">
        <span className="request-summary-icon red"><ClipboardList size={18} /></span>
        <div><small>Open requests</small><strong>{openCount.toLocaleString()}</strong>
          <span>Active in the queue</span></div>
      </div>
      <div className="request-summary-card">
        <span className="request-summary-icon amber"><BellRing size={18} /></span>
        <div><small>Awaiting review</small><strong>{pendingCount.toLocaleString()}</strong>
          <span>Need admin approval</span></div>
      </div>
      <div className="request-summary-card">
        <span className="request-summary-icon green"><Check size={18} /></span>
        <div><small>Fulfilled</small><strong>{fulfilledCount.toLocaleString()}</strong>
          <span>Marked complete</span></div>
      </div>
      <div className="request-summary-card">
        <span className="request-summary-icon red"><AlertTriangle size={18} /></span>
        <div><small>Urgent / emergency</small><strong>{urgentCount.toLocaleString()}</strong>
          <span>Open high-priority requests</span></div>
      </div>
    </div>
    <div className="panel table-panel request-table-panel">
      <div className="table-top"><div><h2>Request queue</h2><p>Review requests and resolve their lifecycle status.</p></div>
        <span className="table-total">{filtered.length} results</span></div>
      <div className="table-scroll"><table><thead><tr>
        <th>REQUEST ID</th><th>PATIENT</th><th>BLOOD GROUP</th><th>UNITS</th><th>HOSPITAL</th>
        <th>DISTRICT</th><th>URGENCY</th><th>STATUS</th><th>ACTIONS</th>
      </tr></thead><tbody>
        {filtered.map(request => <tr key={request.id}
          className={String(request.urgency || "").toLowerCase() === "emergency"
            && request.status === "open" ? "emergency-request-row" : ""}>
          <td><span className="id-code">#{request.id.slice(0, 8)}</span></td>
          <td><strong>{request.requesterName || "—"}</strong><small className="cell-sub">{formatDate(request.createdAt)}</small></td>
          <td><span className="blood-chip">{request.bloodGroup || "—"}</span></td>
          <td>{request.units || "—"}</td><td>{request.hospital || "—"}</td><td>{request.city || "—"}</td>
          <td><UrgencyBadge urgency={request.urgency} /></td><td><StatusBadge status={request.status} /></td>
          <td><div className="row-actions">
            <button className="action-button" onClick={() => onReview(request)}>Review</button>
            {request.status === "open" && request.reviewStatus !== "approved" &&
              <button className="action-button action-verify" onClick={() => onAction("approve", request)}>Approve</button>}
            {request.status === "open" && <>
              <button className="icon-action" title="Close request"
                onClick={() => onAction("closed", request)}><X size={15} /></button>
              <button className="icon-action action-done" title="Mark fulfilled"
                onClick={() => onAction("fulfilled", request)}><Check size={15} /></button>
            </>}
          </div></td>
        </tr>)}
      </tbody></table>
      {!filtered.length && <EmptyState text={search ? "No requests match your search." : "No blood requests have been submitted yet."} />}
      </div>
    </div>
  </section>;
}

function HospitalsPage({ hospitals, search, onAdd, onView, onEdit, onDelete }) {
  const filtered = hospitals.filter(hospital => [
    hospital.name, hospital.district, hospital.address, hospital.phone
  ].some(value => String(value || "").toLowerCase().includes(search.toLowerCase())));
  return <section>
    <PageTitle eyebrow="HEALTHCARE NETWORK" title="Hospitals"
      description="Manage the hospitals and medical centers listed in LifeLink."
      trailing={<button className="button button-primary" onClick={onAdd}><Plus size={16} /> Add hospital</button>} />
    <div className="panel table-panel">
      <div className="table-top"><div><h2>Hospital directory</h2><p>Directory information available to signed-in users.</p></div>
        <span className="table-total">{filtered.length} hospitals</span></div>
      <div className="table-scroll"><table><thead><tr>
        <th>HOSPITAL</th><th>DISTRICT</th><th>ADDRESS</th><th>PHONE</th><th>ADDED</th><th>ACTIONS</th>
      </tr></thead><tbody>
        {filtered.map(hospital => <tr key={hospital.id}>
          <td><div className="table-person"><span className="hospital-icon"><Building2 size={16} /></span>
            <strong>{hospital.name || "—"}</strong></div></td>
          <td>{hospital.district || "—"}</td><td>{hospital.address || "—"}</td>
          <td>{hospital.phone || "—"}</td><td>{formatDate(hospital.createdAt)}</td>
          <td><div className="row-actions"><button className="action-button" onClick={() => onView(hospital)}>View</button>
            <button className="action-button" onClick={() => onEdit(hospital)}>Edit</button>
            <button className="icon-action danger" title="Delete hospital" onClick={() => onDelete(hospital)}>
              <Trash2 size={15} /></button></div></td>
        </tr>)}
      </tbody></table>
      {!filtered.length && <EmptyState text={search ? "No hospitals match your search." : "Add a hospital to build your directory."} />}
      </div>
    </div>
  </section>;
}

function ReportsPage({ donors, requests, donations }) {
  const thisMonth = new Date();
  const monthDonations = donations.filter(item => {
    const date = valueDate(item.date);
    return date && date.getMonth() === thisMonth.getMonth()
      && date.getFullYear() === thisMonth.getFullYear();
  });
  const districtStats = Object.entries(donors.reduce((stats, donor) => {
    const district = donor.district || donor.city || "Not set";
    stats[district] = (stats[district] || 0) + 1;
    return stats;
  }, {})).sort((a, b) => b[1] - a[1]).slice(0, 8);
  const groupStats = bloodGroups.map(group => ({
    label: group, value: donors.filter(donor => donor.bloodGroup === group).length
  }));
  const requestStats = requestStatuses.map(status => ({
    label: status, value: requests.filter(request => request.status === status).length
  })).filter(item => item.value);
  const maxDistrict = Math.max(1, ...districtStats.map(item => item[1]));
  return <section>
    <PageTitle eyebrow="INSIGHTS & ANALYTICS" title="Reports"
      description="Operational snapshots of donor activity, requests, and donations." />
    <div className="stats-grid report-stats">
      <StatCard label="Total donations" value={donations.length} note="Recorded donation events"
        icon={CircleDollarSign} tone="red" trend="All time" />
      <StatCard label="Monthly donations" value={monthDonations.length}
        note={thisMonth.toLocaleString(undefined, { month: "long", year: "numeric" })}
        icon={Activity} tone="green" trend="Current month" />
      <StatCard label="Fulfilled requests" value={requests.filter(item => item.status === "fulfilled").length}
        note="Successfully resolved" icon={Check} tone="blue" trend="All time" />
      <StatCard label="Pending requests" value={requests.filter(item =>
        item.status === "open" && item.reviewStatus !== "approved").length}
        note="Awaiting review" icon={BellRing} tone="amber" trend="Needs review" />
    </div>
    <div className="reports-grid">
      <div className="panel report-panel"><PanelHeading title="Donors by blood group" subtitle="Distribution across registered donors" />
        <BloodGroupChart groups={groupStats} /></div>
      <div className="panel report-panel"><PanelHeading title="Blood request outcomes" subtitle="Requests grouped by current status" />
        <div className="report-status-list">{requestStatuses.map(status => {
          const value = requestStats.find(item => item.label === status)?.value || 0;
          const total = Math.max(1, requests.length);
          return <div className="report-status" key={status}><div><span>{status}</span><strong>{value}</strong></div>
            <div className="progress-track"><span className={`progress-${status}`}
              style={{ width: `${value / total * 100}%` }} /></div></div>;
        })}</div></div>
      <div className="panel report-panel wide-report"><PanelHeading title="Donor distribution by district" subtitle="Top districts by donor profile count" />
        {districtStats.length ? <div className="district-chart">{districtStats.map(([district, value]) =>
          <div className="district-bar-row" key={district}><span>{district}</span>
            <div className="district-track"><div style={{ width: `${value / maxDistrict * 100}%` }} /></div>
            <strong>{value}</strong></div>)}</div> : <EmptyState text="No donor district data available." />}</div>
      <div className="panel report-panel"><PanelHeading title="Request statistics" subtitle="At-a-glance workload" />
        <div className="report-stat-list">
          <div><span>Open requests</span><strong>{requests.filter(item => item.status === "open").length}</strong></div>
          <div><span>Urgent / emergency</span><strong>{requests.filter(item =>
            ["urgent", "emergency"].includes(String(item.urgency || "").toLowerCase())).length}</strong></div>
          <div><span>Donors available</span><strong>{donors.filter(item => item.isAvailable && item.isVerified
            && item.accountStatus !== "suspended").length}</strong></div>
          <div><span>Donor profiles</span><strong>{donors.length}</strong></div>
        </div></div>
    </div>
  </section>;
}

function SettingsPage({ profile, user, settings, onSaveProfile, onSaveSettings }) {
  const [name, setName] = useState(profile.name || user.displayName || "");
  const [appName, setAppName] = useState(settings.appName || "LifeLink");
  const [supportEmail, setSupportEmail] = useState(settings.supportEmail || "");
  const [toggles, setToggles] = useState({
    notificationsEnabled: settings.notificationsEnabled !== false,
    matchingRequests: settings.matchingRequests !== false,
    donorResponses: settings.donorResponses !== false,
    requestFulfilled: settings.requestFulfilled !== false,
    donationReminders: settings.donationReminders !== false
  });
  const [reminderDays, setReminderDays] = useState(settings.donationReminderAfterDays || 120);
  const [appSettingsError, setAppSettingsError] = useState("");
  const [saving, setSaving] = useState("");

  useEffect(() => {
    setAppName(settings.appName || "LifeLink");
    setSupportEmail(settings.supportEmail || "");
    setReminderDays(settings.donationReminderAfterDays || 120);
    setToggles({
      notificationsEnabled: settings.notificationsEnabled !== false,
      matchingRequests: settings.matchingRequests !== false,
      donorResponses: settings.donorResponses !== false,
      requestFulfilled: settings.requestFulfilled !== false,
      donationReminders: settings.donationReminders !== false
    });
  }, [settings]);

  return <section>
    <PageTitle eyebrow="WORKSPACE PREFERENCES" title="Settings"
      description="Manage your administrator profile and application-wide preferences." />
    <div className="settings-grid">
      <div className="panel settings-panel"><PanelHeading title="Admin profile" subtitle="Your secure workspace identity" />
        <div className="settings-form">
          <label>Full name<input value={name} onChange={event => setName(event.target.value)} /></label>
          <label>Email address<input value={user.email || ""} disabled /></label>
          <label>Role<input value="Administrator" disabled /></label>
          <button className="button button-primary" disabled={saving === "profile" || !name.trim()}
            onClick={async () => {
              setSaving("profile");
              try { await onSaveProfile(name.trim()); } finally { setSaving(""); }
            }}>{saving === "profile" ? "Saving…" : "Save profile"}</button>
        </div></div>
      <div className="panel settings-panel"><PanelHeading title="Application settings" subtitle="Public contact and display details" />
        <div className="settings-form">
          <label>Application name<input value={appName} onChange={event => setAppName(event.target.value)} /></label>
          <label>Support email<input type="email" value={supportEmail}
            onChange={event => setSupportEmail(event.target.value)} placeholder="support@example.org" /></label>
          <label>Donation reminder interval (days)<input type="number" min="60" max="365"
            value={reminderDays} onChange={event => {
              setReminderDays(event.target.value);
              setAppSettingsError("");
            }} /></label>
          {appSettingsError && <div className="form-error">{appSettingsError}</div>}
          <button className="button button-primary" disabled={saving === "app" || !appName.trim()}
            onClick={async () => {
              setSaving("app");
              try {
                const days = Number(reminderDays);
                if (!Number.isInteger(days) || days < 60 || days > 365) {
                  setAppSettingsError("Donation reminder interval must be between 60 and 365 days.");
                  return;
                }
                setAppSettingsError("");
                await onSaveSettings({
                  appName: appName.trim(),
                  supportEmail: supportEmail.trim(),
                  donationReminderAfterDays: days
                });
              } finally { setSaving(""); }
            }}>{saving === "app" ? "Saving…" : "Save application settings"}</button>
        </div></div>
      <div className="panel settings-panel notification-settings">
        <PanelHeading title="Notification settings" subtitle="Choose which server-generated alerts are delivered." />
        <ToggleRow title="Enable notification delivery" note="Master switch for LifeLink push notifications."
          checked={toggles.notificationsEnabled} onChange={value =>
            setToggles(current => ({ ...current, notificationsEnabled: value }))} />
        <div className="toggle-divider" />
        {[
          ["matchingRequests", "New matching blood requests", "Notify eligible donors in the request district."],
          ["donorResponses", "Donor responses", "Notify seekers when a donor responds."],
          ["requestFulfilled", "Request fulfilled", "Notify request owners and responding donors."],
          ["donationReminders", "Donation reminders", "Send eligible donors a monthly reminder."]
        ].map(([key, title, note]) => <ToggleRow key={key} title={title} note={note}
          checked={toggles[key] && toggles.notificationsEnabled}
          disabled={!toggles.notificationsEnabled}
          onChange={value => setToggles(current => ({ ...current, [key]: value }))} />)}
        <button className="button button-primary settings-save"
          disabled={saving === "notifications"} onClick={async () => {
            setSaving("notifications");
            try { await onSaveSettings(toggles); } finally { setSaving(""); }
          }}>{saving === "notifications" ? "Saving…" : "Save notification settings"}</button>
      </div>
      <div className="settings-footnote"><ShieldCheck size={17} />
        <span>High-impact donor and request actions are validated by authenticated Cloud Functions.</span></div>
    </div>
  </section>;
}

function ToggleRow({ title, note, checked, onChange, disabled = false }) {
  return <div className={`toggle-row ${disabled ? "toggle-disabled" : ""}`}>
    <div><strong>{title}</strong><small>{note}</small></div>
    <button className={`switch ${checked ? "switch-on" : ""}`} role="switch"
      aria-checked={checked} disabled={disabled} onClick={() => onChange(!checked)}>
      <span /></button>
  </div>;
}

function PageTitle({ eyebrow, title, description, trailing }) {
  return <div className="page-heading compact-heading">
    <div><span className="eyebrow">{eyebrow}</span><h1>{title}</h1><p>{description}</p></div>
    {trailing && <div className="heading-trailing">{trailing}</div>}
  </div>;
}

function StatusBadge({ status }) {
  const normalized = String(status || "unknown").toLowerCase();
  const labels = { open: "Open", fulfilled: "Fulfilled", closed: "Closed",
    cancelled: "Cancelled", available: "Available", unavailable: "Unavailable",
    verified: "Verified", pending: "Pending", suspended: "Suspended" };
  return <span className={`status-badge status-${normalized}`}>
    <i />{labels[normalized] || status || "Unknown"}</span>;
}

function UrgencyBadge({ urgency }) {
  const normalized = String(urgency || "Normal").toLowerCase();
  return <span className={`urgency-badge urgency-${normalized}`}>
    {normalized === "emergency" && <AlertTriangle size={12} />}{urgency || "Normal"}</span>;
}

function EmptyState({ text }) {
  return <div className="empty-state"><span className="empty-icon"><Droplet size={20} /></span><p>{text}</p></div>;
}

function DonorModal({ donor, onClose }) {
  return <Modal title="Donor profile" onClose={onClose}>
    <div className="detail-hero"><span className="detail-avatar">{(donor.name || "D").slice(0, 1).toUpperCase()}</span>
      <div><h3>{donor.name || "Donor"}</h3><span>{donor.bloodGroup || "Blood group not set"}</span></div>
      <StatusBadge status={donor.isVerified ? "verified" : "pending"} /></div>
    <DetailGrid items={[
      ["Donor ID", donor.id], ["Email", donor.email || "—"], ["Phone", donor.phone || "—"],
      ["District", donor.district || donor.city || "—"], ["Age", donor.age || "—"],
      ["Availability", donor.accountStatus === "suspended" ? "Suspended"
        : donor.isAvailable ? "Available" : "Unavailable"],
      ["Total donations", donor.totalDonations ?? "—"], ["Registered", formatDate(donor.registeredAt)]
    ]} />
  </Modal>;
}

function RequestModal({ request, onClose }) {
  return <Modal title="Request review" onClose={onClose}>
    <div className="request-detail-banner"><span className="blood-chip">{request.bloodGroup || "—"}</span>
      <div><strong>{request.requesterName || "Patient request"}</strong>
        <small>Submitted {formatDate(request.createdAt, { dateStyle: "medium", timeStyle: "short" })}</small></div>
      <StatusBadge status={request.status} /></div>
    <DetailGrid items={[
      ["Request ID", request.id], ["Required units", request.units || "—"],
      ["Hospital", request.hospital || "—"], ["District", request.city || "—"],
      ["Urgency", request.urgency || "Normal"], ["Review", request.reviewStatus || "Not reviewed"],
      ["Contact", request.phone || "—"], ["Seeker ID", request.seekerUid || request.requesterId || "—"],
      ["Notes", request.note || "No additional notes"]
    ]} />
  </Modal>;
}

function HospitalDetailsModal({ hospital, onClose }) {
  return <Modal title="Hospital details" onClose={onClose}>
    <div className="detail-hero"><span className="hospital-icon"><Building2 size={18} /></span>
      <div><h3>{hospital.name || "Hospital"}</h3>
        <span>{hospital.district || "District not set"}</span></div></div>
    <DetailGrid items={[
      ["Hospital ID", hospital.id], ["District", hospital.district || "—"],
      ["Address", hospital.address || "—"], ["Phone", hospital.phone || "—"],
      ["Added", formatDate(hospital.createdAt)], ["Last updated", formatDate(hospital.updatedAt)]
    ]} />
  </Modal>;
}

function DetailGrid({ items }) {
  return <div className="detail-grid">{items.map(([label, value]) =>
    <div key={label}><span>{label}</span><strong>{value}</strong></div>)}</div>;
}

function Modal({ title, onClose, children }) {
  return <div className="modal-backdrop" onMouseDown={event => {
    if (event.target === event.currentTarget) onClose();
  }}><div className="modal-card">
    <div className="modal-heading"><h2>{title}</h2><button className="close-button"
      aria-label="Close dialog" onClick={onClose}><X size={19} /></button></div>
    {children}
  </div></div>;
}

function HospitalModal({ hospital, onClose, onSave }) {
  const [name, setName] = useState(hospital?.name || "");
  const [district, setDistrict] = useState(hospital?.district || "");
  const [address, setAddress] = useState(hospital?.address || "");
  const [phone, setPhone] = useState(hospital?.phone || "");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  return <Modal title={hospital ? "Edit hospital" : "Add hospital"} onClose={onClose}>
    <form className="hospital-form" onSubmit={async event => {
      event.preventDefault();
      if (!name.trim() || !district.trim()) { setError("Hospital name and district are required."); return; }
      setError("");
      setSaving(true);
      await onSave({ name: name.trim(), district: district.trim(), address: address.trim(), phone: phone.trim() });
      setSaving(false);
    }}>
      <label>Hospital name<input required value={name} onChange={event => setName(event.target.value)} /></label>
      <label>District<input required value={district} onChange={event => setDistrict(event.target.value)} /></label>
      <label>Address<input value={address} onChange={event => setAddress(event.target.value)} /></label>
      <label>Contact phone<input value={phone} onChange={event => setPhone(event.target.value)} /></label>
      {error && <div className="form-error">{error}</div>}
      <div className="modal-actions"><button type="button" className="button button-quiet" onClick={onClose}>Cancel</button>
        <button className="button button-primary" disabled={saving}>{saving ? "Saving…" : "Save hospital"}</button></div>
    </form>
  </Modal>;
}

export default App;
