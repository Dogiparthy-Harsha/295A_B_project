import React, { useState, useEffect } from 'react';
import { getWishlist, removeFromWishlist, getConversations, getHistoryById, addToWishlist, getProfile, changePassword, getProfileStats, getPreferences, updatePreferences } from '../api/visionClaw';
import { ShoppingBag, Heart, User, Trash2, ArrowLeft, ExternalLink, Loader, Lock, Mail, Phone, CheckCircle, AlertCircle, Eye, EyeOff, Search, Calendar, TrendingUp, Star, Clock, Shield, Package, Settings, Plus, X } from 'lucide-react';
import '../index.css';

export default function Dashboard({ view, setView }) {
  const [wishlist, setWishlist] = useState([]);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [savingItem, setSavingItem] = useState(null);

  // Profile state
  const [profile, setProfile] = useState(null);
  const [stats, setStats] = useState(null);
  const [pwForm, setPwForm] = useState({ current: '', next: '', confirm: '' });
  const [showPw, setShowPw] = useState({ current: false, next: false, confirm: false });
  const [pwStatus, setPwStatus] = useState(null); // { type: 'success'|'error', msg }
  const [pwLoading, setPwLoading] = useState(false);

  // Preferences state
  const EMPTY_PREFS = { device_os: '', clothing_size: '', shoe_size: '', gender: '', favorite_color: '', condition_preference: '', budget_range: '', custom_notes: '', custom_fields: [] };
  const [prefs, setPrefs] = useState(EMPTY_PREFS);
  const [prefStatus, setPrefStatus] = useState(null);
  const [prefSaving, setPrefSaving] = useState(false);

  const handlePrefChange = (key, value) => setPrefs(prev => ({ ...prev, [key]: value }));
  const addCustomField = () => setPrefs(prev => ({ ...prev, custom_fields: [...(prev.custom_fields || []), { key: '', value: '' }] }));
  const removeCustomField = (idx) => setPrefs(prev => ({ ...prev, custom_fields: prev.custom_fields.filter((_, i) => i !== idx) }));
  const updateCustomField = (idx, field, val) => setPrefs(prev => ({
    ...prev,
    custom_fields: prev.custom_fields.map((f, i) => i === idx ? { ...f, [field]: val } : f)
  }));

  const handleSavePreferences = async (e) => {
    e.preventDefault();
    setPrefSaving(true);
    setPrefStatus(null);
    try {
      // Clean: strip empty custom fields
      const cleanData = { ...prefs, custom_fields: (prefs.custom_fields || []).filter(f => f.key && f.value) };
      await updatePreferences(cleanData);
      setPrefStatus({ type: 'success', msg: 'Preferences saved!' });
      setTimeout(() => setPrefStatus(null), 3000);
    } catch (err) {
      setPrefStatus({ type: 'error', msg: err.message || 'Failed to save preferences.' });
    } finally {
      setPrefSaving(false);
    }
  };


  const handleSaveToWishlist = async (item, source) => {
    const trackingId = item.url || item.title;
    setSavingItem(trackingId);
    try {
      await addToWishlist({
        title: item.title,
        price: item.price,
        image_url: item.image_url || item.image,
        url: item.url,
        source: source
      });
    } catch (e) { console.error(e); }
    setSavingItem(null);
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (pwForm.next !== pwForm.confirm) {
      setPwStatus({ type: 'error', msg: 'New passwords do not match.' });
      return;
    }
    setPwLoading(true);
    setPwStatus(null);
    try {
      await changePassword(pwForm.current, pwForm.next);
      setPwStatus({ type: 'success', msg: 'Password changed successfully!' });
      setPwForm({ current: '', next: '', confirm: '' });
    } catch (err) {
      setPwStatus({ type: 'error', msg: err.message || 'Failed to change password.' });
    } finally {
      setPwLoading(false);
    }
  };




  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        if (view === 'wishlist') {
          const data = await getWishlist();
          setWishlist(data || []);
        } else if (view === 'history') {
          const convs = await getConversations();
          const allDetails = await Promise.all(convs.map(c => getHistoryById(c.id)));
          
          let allProducts = [];
          allDetails.forEach(messages => {
            if (Array.isArray(messages)) {
              messages.forEach(msg => {
                if (msg.results) {
                  const ts = msg.timestamp ? new Date(msg.timestamp).getTime() : 0;
                  if (msg.results.amazon) allProducts.push(...msg.results.amazon.map(i => ({...i, source: 'amazon', _ts: ts})));
                  if (msg.results.ebay) allProducts.push(...msg.results.ebay.map(i => ({...i, source: 'ebay', _ts: ts})));
                }
              });
            }
          });

          // Sort newest-first by message timestamp
          allProducts.sort((a, b) => (b._ts || 0) - (a._ts || 0));

          // Deduplicate by URL/title, keeping the newest occurrence
          const uniqueMap = new Map();
          allProducts.forEach(item => {
            const key = item.url || item.title;
            if (!uniqueMap.has(key)) uniqueMap.set(key, item);
          });
          setHistory(Array.from(uniqueMap.values()));

        } else if (view === 'profile') {
          const [profileData, statsData, prefsData] = await Promise.all([
            getProfile(),
            getProfileStats(),
            getPreferences()
          ]);
          setProfile(profileData);
          setStats(statsData);
          if (prefsData) {
            setPrefs({ ...EMPTY_PREFS, ...prefsData, custom_fields: prefsData.custom_fields || [] });
          }
        }
      } catch (err) {
        console.error("Dashboard fetch error:", err);
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, [view]);

  const removeSavedItem = async (id) => {
    try {
      await removeFromWishlist(id);
      setWishlist(prev => prev.filter(item => item.id !== id));
    } catch (err) {
      console.error("Failed to remove item", err);
    }
  };

  return (
    <div className="absolute inset-0 z-40 bg-black overflow-y-auto text-white">
      {/* Background Gradients */}
      <div className="fixed inset-0 pointer-events-none" style={{
        background: `radial-gradient(circle at 50% 0%, rgba(139, 92, 246, 0.15), transparent 40%),
                     linear-gradient(180deg, #05060a 0%, #090b14 100%)`
      }} />

      <div className="relative z-10 min-h-screen" style={{ maxWidth: 1120, margin: '0 auto', padding: '24px 48px 128px' }}>
        <button
          onClick={() => setView('camera')}
          className="mb-8 flex items-center gap-2 text-white/50 hover:text-white transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
          Back to Camera
        </button>

        {view === 'wishlist' && (
          <div>
            <div className="flex items-center gap-3 mb-8">
              <div className="p-3 bg-pink-500/20 rounded-2xl ring-1 ring-pink-500/30">
                <Heart className="w-6 h-6 text-pink-400" />
              </div>
              <h2 className="text-3xl font-bold">My Wishlist</h2>
            </div>
            
            {loading ? (
              <div className="text-white/50">Loading saved items...</div>
            ) : wishlist.length === 0 ? (
              <div className="text-white/40 p-10 border border-white/5 rounded-3xl text-center bg-white/5">
                Your wishlist is empty. Tap the heart icon on any product to save it here!
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {wishlist.map(item => (
                  <div key={item.id} className="bg-white/5 border border-white/10 rounded-2xl p-4 flex flex-col hover:bg-white/10 transition group">
                    {item.image_url && (
                      <img src={item.image_url} alt={item.title} className="w-full h-40 object-contain rounded-xl mb-4 bg-white/5" />
                    )}
                    <h3 className="font-semibold text-white/90 line-clamp-2 mb-2">{item.title}</h3>
                    <div className="flex justify-between items-end mt-auto pt-4">
                      <span className="text-emerald-400 font-bold">{item.price}</span>
                      <span className="text-xs text-white/40 uppercase tracking-widest">{item.source}</span>
                    </div>
                    
                    <div className="flex gap-2 mt-4 pt-4 border-t border-white/10">
                      <a href={item.url} target="_blank" rel="noreferrer" className="flex-1 bg-white/10 hover:bg-white/20 text-center py-2 rounded-xl text-sm font-medium transition flex items-center justify-center gap-2">
                        View Deal <ExternalLink className="w-3 h-3" />
                      </a>
                      <button onClick={() => removeSavedItem(item.id)} className="p-2 bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 rounded-xl transition">
                        <Trash2 className="w-5 h-5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {view === 'history' && (
          <div>
            <div className="flex items-center gap-3 mb-8">
              <div className="p-3 bg-violet-500/20 rounded-2xl ring-1 ring-violet-500/30">
                <ShoppingBag className="w-6 h-6 text-violet-400" />
              </div>
              <h2 className="text-3xl font-bold">Search History</h2>
            </div>
            
            {loading ? (
              <div className="flex items-center justify-center py-10 w-full"><Loader className="w-8 h-8 animate-spin text-white/40" /></div>
            ) : history.length === 0 ? (
              <div className="text-white/40 p-10 border border-white/5 rounded-3xl text-center bg-white/5">
                No past products found.
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {history.map((item, idx) => {
                  const imgUrl = item.image_url || item.image;
                  const isSaving = savingItem === (item.url || item.title);
                  return (
                    <div key={idx} className="bg-white/5 border border-white/10 rounded-2xl p-4 flex flex-col hover:bg-white/10 transition group relative">
                      <button 
                        onClick={(e) => { e.stopPropagation(); handleSaveToWishlist(item, item.source); }} 
                        disabled={isSaving} 
                        className="absolute top-3 right-3 p-2 bg-black/60 shadow-lg text-white/50 rounded-full opacity-0 group-hover:opacity-100 transition hover:bg-pink-500/20 hover:text-pink-400 z-20 hover:scale-110 active:scale-95"
                      >
                        <Heart className={`w-4 h-4 ${isSaving ? 'animate-pulse text-pink-400 fill-pink-400/20' : ''}`} />
                      </button>
                      
                      {imgUrl && <img src={imgUrl} alt={item.title} className="w-full h-40 object-contain rounded-xl mb-4 bg-white/5" />}
                      <h3 className="font-semibold text-white/90 line-clamp-2 mb-2">{item.title || 'Unknown Product'}</h3>
                      
                      <div className="flex justify-between items-end mt-auto pt-4">
                        <span className="text-emerald-400 font-bold">{item.price || 'N/A'}</span>
                        <span className="text-xs text-white/40 uppercase tracking-widest">{item.source}</span>
                      </div>
                      
                      <div className="flex gap-2 mt-4 pt-4 border-t border-white/10">
                        <a onClick={e => e.stopPropagation()} href={item.url || '#'} target="_blank" rel="noreferrer" className="flex-1 bg-white/10 hover:bg-white/20 text-center py-2 rounded-xl text-sm font-medium transition flex items-center justify-center gap-2">
                          View Deal <ExternalLink className="w-3 h-3" />
                        </a>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {view === 'profile' && (
          <div>
            {loading ? (
              /* Skeleton loader (Guideline 6) */
              <div className="flex flex-col gap-6">
                <div className="skeleton" style={{ height: 160, borderRadius: 16 }} />
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                  {[1,2,3,4].map(i => <div key={i} className="skeleton" style={{ height: 112, borderRadius: 16 }} />)}
                </div>
                <div className="skeleton" style={{ height: 200, borderRadius: 16 }} />
              </div>
            ) : (
              <>
                {/* ── HERO ── */}
                <div className="profile-hero profile-animate" style={{ padding: 32, marginBottom: 32 }}>
                  <div className="relative z-10 flex items-center gap-4" style={{ marginBottom: 24 }}>
                    <div className="profile-avatar">
                      {profile?.username ? profile.username[0].toUpperCase() : '?'}
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <h2 style={{ fontSize: '1.5rem', fontWeight: 700, color: '#fff', lineHeight: 1.2, marginBottom: 4 }} className="truncate">
                        {profile?.username || '—'}
                      </h2>
                      <div className="flex flex-wrap items-center" style={{ gap: 8 }}>
                        <span style={{
                          display: 'inline-flex', alignItems: 'center', gap: 4,
                          fontSize: '0.65rem', letterSpacing: '0.08em', textTransform: 'uppercase',
                          color: 'rgba(196, 181, 253, 0.9)', fontWeight: 600,
                          background: 'rgba(139, 92, 246, 0.12)', padding: '4px 10px',
                          borderRadius: 100, border: '1px solid rgba(139, 92, 246, 0.18)'
                        }}>
                          <Star className="w-3 h-3" /> Member
                        </span>
                        {stats?.member_since && (
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, fontSize: '0.7rem', color: 'rgba(255,255,255,0.4)' }}>
                            <Calendar className="w-3 h-3" />
                            Since {new Date(stats.member_since).toLocaleDateString('en-US', { month: 'short', year: 'numeric' })}
                          </span>
                        )}
                      </div>
                    </div>
                  </div>

                  {/* Contact row */}
                  <div className="relative z-10 grid grid-cols-1 sm:grid-cols-2" style={{ gap: 12 }}>
                    <div className="flex items-center" style={{ gap: 12, background: 'rgba(255,255,255,0.05)', borderRadius: 12, padding: '12px 16px', border: '1px solid rgba(255,255,255,0.06)' }}>
                      <Mail className="w-4 h-4 text-sky-400 shrink-0" />
                      <div style={{ minWidth: 0 }}>
                        <p style={{ fontSize: '0.6rem', color: 'rgba(255,255,255,0.4)', textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 2 }}>Email</p>
                        <p style={{ fontSize: '0.875rem', color: 'rgba(255,255,255,0.9)', fontWeight: 500 }} className="truncate">{profile?.email || <span style={{ color: 'rgba(255,255,255,0.25)', fontStyle: 'italic' }}>Not set</span>}</p>
                      </div>
                    </div>
                    <div className="flex items-center" style={{ gap: 12, background: 'rgba(255,255,255,0.05)', borderRadius: 12, padding: '12px 16px', border: '1px solid rgba(255,255,255,0.06)' }}>
                      <Phone className="w-4 h-4 text-sky-400 shrink-0" />
                      <div style={{ minWidth: 0 }}>
                        <p style={{ fontSize: '0.6rem', color: 'rgba(255,255,255,0.4)', textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 2 }}>Phone</p>
                        <p style={{ fontSize: '0.875rem', color: 'rgba(255,255,255,0.9)', fontWeight: 500 }} className="truncate">{profile?.phone_number || <span style={{ color: 'rgba(255,255,255,0.25)', fontStyle: 'italic' }}>Not set</span>}</p>
                      </div>
                    </div>
                  </div>
                </div>

                {/* ── STATS ── */}
                {stats && (
                  <div className="grid grid-cols-2 sm:grid-cols-4 profile-animate profile-animate-d1" style={{ gap: 16, marginBottom: 32 }}>
                    {[
                      { icon: <Search className="w-4 h-4 text-violet-400" />, bg: 'rgba(139,92,246,0.12)', border: 'rgba(139,92,246,0.18)', value: stats.total_searches || 0, label: 'Searches' },
                      { icon: <Heart className="w-4 h-4 text-pink-400" />,   bg: 'rgba(236,72,153,0.12)',  border: 'rgba(236,72,153,0.18)',  value: stats.wishlist_count || 0, label: 'Saved' },
                      { icon: <ShoppingBag className="w-4 h-4 text-sky-400" />, bg: 'rgba(14,165,233,0.12)', border: 'rgba(14,165,233,0.18)', value: stats.total_conversations || 0, label: 'Sessions' },
                      { icon: <TrendingUp className="w-4 h-4 text-emerald-400" />, bg: 'rgba(16,185,129,0.12)', border: 'rgba(16,185,129,0.18)', value: stats.favorite_platform || '—', label: 'Top Source' },
                    ].map((s, i) => (
                      <div key={i} className="profile-stat-card">
                        <div className="stat-icon" style={{ background: s.bg, border: `1px solid ${s.border}`, marginBottom: 16 }}>
                          {s.icon}
                        </div>
                        <p style={{ fontSize: '1.5rem', fontWeight: 700, color: '#fff', lineHeight: 1.2, marginBottom: 4, textTransform: typeof s.value === 'string' ? 'capitalize' : 'none' }}>{s.value}</p>
                        <p style={{ fontSize: '0.65rem', color: 'rgba(255,255,255,0.4)', textTransform: 'uppercase', letterSpacing: '0.1em', fontWeight: 500 }}>{s.label}</p>
                      </div>
                    ))}
                  </div>
                )}

                {/* ── SHOPPING PREFERENCES ── */}
                <div className="profile-section-card profile-animate profile-animate-d2" style={{ padding: 24, marginBottom: 32 }}>
                  <div className="profile-section-header">
                    <Settings className="w-4 h-4 text-violet-400" />
                    <h3 style={{ fontSize: '0.75rem', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em', color: 'rgba(255,255,255,0.5)' }}>Shopping Preferences</h3>
                  </div>

                  {prefStatus && (
                    <div className="flex items-center" style={{
                      gap: 8, marginBottom: 16, padding: '10px 16px', borderRadius: 12, fontSize: '0.85rem', fontWeight: 500,
                      background: prefStatus.type === 'success' ? 'rgba(16,185,129,0.08)' : 'rgba(239,68,68,0.08)',
                      color: prefStatus.type === 'success' ? '#34d399' : '#f87171',
                      border: `1px solid ${prefStatus.type === 'success' ? 'rgba(16,185,129,0.15)' : 'rgba(239,68,68,0.15)'}`
                    }}>
                      {prefStatus.type === 'success' ? <CheckCircle className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
                      {prefStatus.msg}
                    </div>
                  )}

                  <form onSubmit={handleSavePreferences}>
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16, marginBottom: 16 }}>
                      {/* Device OS */}
                      <div>
                        <label className="profile-label">Device / OS</label>
                        <select className="profile-select" value={prefs.device_os || ''} onChange={e => handlePrefChange('device_os', e.target.value)}>
                          <option value="">Select...</option>
                          <option value="ios">iOS (iPhone/iPad)</option>
                          <option value="android">Android</option>
                          <option value="windows">Windows</option>
                          <option value="macos">macOS</option>
                        </select>
                      </div>

                      {/* Gender */}
                      <div>
                        <label className="profile-label">Gender</label>
                        <select className="profile-select" value={prefs.gender || ''} onChange={e => handlePrefChange('gender', e.target.value)}>
                          <option value="">Select...</option>
                          <option value="male">Male</option>
                          <option value="female">Female</option>
                          <option value="non-binary">Non-binary</option>
                          <option value="prefer-not-to-say">Prefer not to say</option>
                        </select>
                      </div>

                      {/* Clothing Size */}
                      <div>
                        <label className="profile-label">Clothing Size</label>
                        <select className="profile-select" value={prefs.clothing_size || ''} onChange={e => handlePrefChange('clothing_size', e.target.value)}>
                          <option value="">Select...</option>
                          {['XS','S','M','L','XL','XXL'].map(s => <option key={s} value={s}>{s}</option>)}
                        </select>
                      </div>

                      {/* Shoe Size */}
                      <div>
                        <label className="profile-label">Shoe Size</label>
                        <input className="profile-input" style={{ paddingRight: 16 }} placeholder="e.g. 10, EU 44" value={prefs.shoe_size || ''} onChange={e => handlePrefChange('shoe_size', e.target.value)} />
                      </div>

                      {/* Favorite Color */}
                      <div>
                        <label className="profile-label">Favorite Color</label>
                        <input className="profile-input" style={{ paddingRight: 16 }} placeholder="e.g. Black, Navy" value={prefs.favorite_color || ''} onChange={e => handlePrefChange('favorite_color', e.target.value)} />
                      </div>

                      {/* Condition */}
                      <div>
                        <label className="profile-label">Condition Preference</label>
                        <select className="profile-select" value={prefs.condition_preference || ''} onChange={e => handlePrefChange('condition_preference', e.target.value)}>
                          <option value="">Select...</option>
                          <option value="new">New</option>
                          <option value="used">Used</option>
                          <option value="refurbished">Refurbished</option>
                          <option value="any">Any</option>
                        </select>
                      </div>

                      {/* Budget */}
                      <div style={{ gridColumn: 'span 2' }}>
                        <label className="profile-label">Budget Range</label>
                        <select className="profile-select" value={prefs.budget_range || ''} onChange={e => handlePrefChange('budget_range', e.target.value)}>
                          <option value="">Select...</option>
                          <option value="budget">Budget-friendly</option>
                          <option value="mid-range">Mid-range</option>
                          <option value="premium">Premium</option>
                          <option value="no-limit">No limit</option>
                        </select>
                      </div>
                    </div>

                    {/* Custom Fields */}
                    <div style={{ marginBottom: 16 }}>
                      <div className="flex items-center" style={{ gap: 8, marginBottom: 12 }}>
                        <label className="profile-label" style={{ marginBottom: 0 }}>Custom Preferences</label>
                        <button type="button" onClick={addCustomField} style={{
                          display: 'inline-flex', alignItems: 'center', gap: 4,
                          fontSize: '0.7rem', color: 'rgba(139,92,246,0.8)', background: 'rgba(139,92,246,0.1)',
                          border: '1px solid rgba(139,92,246,0.2)', borderRadius: 8, padding: '4px 10px',
                          cursor: 'pointer', fontWeight: 500
                        }}>
                          <Plus className="w-3 h-3" /> Add Field
                        </button>
                      </div>
                      {(prefs.custom_fields || []).map((cf, idx) => (
                        <div key={idx} className="flex items-center" style={{ gap: 8, marginBottom: 8 }}>
                          <input className="profile-input" style={{ paddingRight: 16, flex: 1 }} placeholder="Label (e.g. Favorite Brand)" value={cf.key} onChange={e => updateCustomField(idx, 'key', e.target.value)} />
                          <input className="profile-input" style={{ paddingRight: 16, flex: 1 }} placeholder="Value (e.g. Nike)" value={cf.value} onChange={e => updateCustomField(idx, 'value', e.target.value)} />
                          <button type="button" onClick={() => removeCustomField(idx)} style={{
                            background: 'rgba(239,68,68,0.1)', border: '1px solid rgba(239,68,68,0.2)',
                            borderRadius: 8, padding: 6, cursor: 'pointer', color: '#f87171', flexShrink: 0
                          }}>
                            <X className="w-4 h-4" />
                          </button>
                        </div>
                      ))}
                    </div>

                    {/* Notes */}
                    <div style={{ marginBottom: 16 }}>
                      <label className="profile-label">Additional Notes</label>
                      <textarea className="profile-textarea" placeholder="Anything else the AI should know about your preferences..." value={prefs.custom_notes || ''} onChange={e => handlePrefChange('custom_notes', e.target.value)} />
                    </div>

                    <button type="submit" disabled={prefSaving} className="profile-btn-primary">
                      {prefSaving ? <Loader className="w-4 h-4 animate-spin" /> : <CheckCircle className="w-4 h-4" />}
                      {prefSaving ? 'Saving...' : 'Save Preferences'}
                    </button>
                  </form>
                </div>

                {/* ── RECENT ACTIVITY + PRODUCTS (side by side) ── */}
                <div className="grid grid-cols-1 lg:grid-cols-2" style={{ gap: 16, marginBottom: 32 }}>

                  {stats?.recent_searches?.length > 0 && (
                    <div className="profile-section-card profile-animate profile-animate-d2" style={{ padding: 24 }}>
                      <div className="profile-section-header">
                        <Clock className="w-4 h-4 text-violet-400" />
                        <h3 style={{ fontSize: '0.75rem', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em', color: 'rgba(255,255,255,0.5)' }}>Recent Activity</h3>
                      </div>
                      <div style={{ marginLeft: 4 }}>
                        {stats.recent_searches.slice(0, 6).map((s, i) => (
                          <div
                            key={i}
                            className="timeline-item timeline-item-clickable"
                            onClick={() => setView('history')}
                            role="button"
                            tabIndex={0}
                            onKeyDown={e => e.key === 'Enter' && setView('history')}
                          >
                            <p style={{ fontSize: '0.85rem', color: 'rgba(255,255,255,0.75)', fontWeight: 500, lineHeight: 1.4 }}>{s.title}</p>
                            {s.created_at && (
                              <p style={{ fontSize: '0.65rem', color: 'rgba(255,255,255,0.3)', marginTop: 4 }}>
                                {new Date(s.created_at).toLocaleDateString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                              </p>
                            )}
                          </div>
                        ))}
                      </div>
                    </div>
                  )}

                  {stats?.top_products?.length > 0 && (
                    <div className="profile-section-card profile-animate profile-animate-d3" style={{ padding: 24 }}>
                      <div className="profile-section-header">
                        <Package className="w-4 h-4 text-sky-400" />
                        <h3 style={{ fontSize: '0.75rem', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em', color: 'rgba(255,255,255,0.5)' }}>Products Found</h3>
                      </div>
                      <div className="flex flex-col" style={{ gap: 8 }}>
                        {stats.top_products.map((p, i) => (
                          <div key={i} className="flex items-center" style={{ gap: 12, background: 'rgba(255,255,255,0.03)', borderRadius: 12, padding: '10px 12px', border: '1px solid rgba(255,255,255,0.05)' }}>
                            {p.image_url && <img src={p.image_url} alt="" className="profile-product-thumb" />}
                            <div style={{ flex: 1, minWidth: 0 }}>
                              <p style={{ fontSize: '0.85rem', color: 'rgba(255,255,255,0.8)', fontWeight: 500 }} className="truncate">{p.title}</p>
                              <div className="flex items-center" style={{ gap: 8, marginTop: 4 }}>
                                {p.price && <span style={{ fontSize: '0.75rem', color: '#4ade80', fontWeight: 600 }}>{p.price}</span>}
                                <span style={{ fontSize: '0.6rem', color: 'rgba(255,255,255,0.3)', textTransform: 'uppercase', letterSpacing: '0.08em' }}>{p.source}</span>
                              </div>
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>

                {/* ── SECURITY ── */}
                <div className="profile-section-card profile-animate profile-animate-d4" style={{ padding: 24 }}>
                  <div className="profile-section-header">
                    <Shield className="w-4 h-4 text-violet-400" />
                    <h3 style={{ fontSize: '0.75rem', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em', color: 'rgba(255,255,255,0.5)' }}>Change Password</h3>
                  </div>

                  {pwStatus && (
                    <div className="flex items-center" style={{
                      gap: 8, marginBottom: 16, padding: '10px 16px', borderRadius: 12, fontSize: '0.85rem', fontWeight: 500,
                      background: pwStatus.type === 'success' ? 'rgba(16,185,129,0.08)' : 'rgba(239,68,68,0.08)',
                      color: pwStatus.type === 'success' ? '#34d399' : '#f87171',
                      border: `1px solid ${pwStatus.type === 'success' ? 'rgba(16,185,129,0.15)' : 'rgba(239,68,68,0.15)'}`
                    }}>
                      {pwStatus.type === 'success' ? <CheckCircle className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
                      {pwStatus.msg}
                    </div>
                  )}

                  <form onSubmit={handleChangePassword} className="flex flex-col" style={{ gap: 16 }}>
                    {[
                      { key: 'current', label: 'Current Password' },
                      { key: 'next',    label: 'New Password' },
                      { key: 'confirm', label: 'Confirm New Password' }
                    ].map(({ key, label }) => (
                      <div key={key}>
                        <label style={{ display: 'block', fontSize: '0.7rem', color: 'rgba(255,255,255,0.4)', textTransform: 'uppercase', letterSpacing: '0.08em', fontWeight: 500, marginBottom: 8 }}>{label}</label>
                        <div style={{ position: 'relative' }}>
                          <input
                            type={showPw[key] ? 'text' : 'password'}
                            value={pwForm[key]}
                            onChange={e => setPwForm(prev => ({ ...prev, [key]: e.target.value }))}
                            required
                            className="profile-input"
                            placeholder="••••••••"
                          />
                          <button
                            type="button"
                            onClick={() => setShowPw(p => ({ ...p, [key]: !p[key] }))}
                            className="profile-toggle-btn"
                          >
                            {showPw[key] ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                          </button>
                        </div>
                      </div>
                    ))}
                    <div style={{ paddingTop: 8 }}>
                      <button type="submit" disabled={pwLoading} className="profile-btn-primary">
                        {pwLoading ? <Loader className="w-4 h-4 animate-spin" /> : <Lock className="w-4 h-4" />}
                        {pwLoading ? 'Updating…' : 'Update Password'}
                      </button>
                    </div>
                  </form>
                </div>
              </>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
