/* Blocage 7 jours : un numéro qui a déjà commandé ce produit ne peut pas le recommander pendant 7 jours (23/12/2026).
   Vérifie le numéro dès qu'il est écrit ; si déjà commandé, message rouge et la commande ne part pas. */
(function () {
  var VERIF = 'https://n8n.srv2034083.hstgr.cloud/webhook/verif-commande';
  var MSG = window.BLOC7_MSG || 'هاد الرقم ديجا دوز كوموند ديال هاد المنتوج. ما يمكنش تدوز كوموند جديدة حتى يدوز أسبوع.';
  var f = document.querySelector('input[name="telephone"]') || document.getElementById('f-tel');
  if (!f) return;
  var form = f.form;
  var produit = window.PRODUIT_BLOC || (typeof P !== 'undefined' && P && P.produit) || (window.PAGE && window.PAGE.produit) || '';
  if (!produit) return;
  var box = document.createElement('div');
  box.setAttribute('role', 'alert');
  box.style.cssText = 'display:none;color:#c0262d;background:#fdecec;border:1px solid #f3b4b4;border-radius:10px;padding:8px 10px;margin:6px 0 0;font-weight:700;font-size:14px;line-height:1.5;' + (document.documentElement.dir === 'rtl' ? 'text-align:right;direction:rtl' : 'text-align:left;direction:ltr');
  box.textContent = MSG;
  var ancre = f.nextElementSibling && /err/i.test(f.nextElementSibling.className + ' ' + f.nextElementSibling.id) ? f.nextElementSibling : f;
  ancre.parentNode.insertBefore(box, ancre.nextSibling);
  var deja = false, dernier = '', enCours = null;
  function maj() {
    box.style.display = deja ? 'block' : 'none';
    if (form) form.querySelectorAll('button[type="submit"], button:not([type])').forEach(function (b) { b.style.opacity = deja ? '.45' : ''; });
  }
  function verifier() {
    var t = f.value.replace(/\D/g, '');
    if (!/^0?[567]\d{8}$/.test(t)) { deja = false; dernier = ''; maj(); return Promise.resolve(false); }
    if (t === dernier && enCours) return enCours;
    dernier = t;
    enCours = fetch(VERIF, { method: 'POST', body: new URLSearchParams({ telephone: t, produit: produit }) })
      .then(function (r) { return r.json(); })
      .then(function (d) { if (dernier === t) { deja = !!(d && d.deja); maj(); } return deja; })
      .catch(function () { return false; });
    return enCours;
  }
  f.addEventListener('input', function () { if (f.value.replace(/\D/g, '').length >= 9) verifier(); else { deja = false; maj(); } });
  f.addEventListener('blur', verifier);
  if (form) form.addEventListener('submit', function (ev) {
    if (deja) { ev.preventDefault(); ev.stopImmediatePropagation(); maj(); try { f.focus(); } catch (e) {} }
  }, true);
  // Si le serveur refuse (409), afficher le même message
  var origFetch = window.fetch;
  window.fetch = function (u) {
    return origFetch.apply(this, arguments).then(function (r) {
      if (r.status === 409 && String(u).indexOf('/webhook/') > -1 && String(u).indexOf('verif-commande') < 0) {
        deja = true; maj();
        setTimeout(function () { ['errForm', 'e-go'].forEach(function (id) { var e = document.getElementById(id); if (e) e.textContent = MSG; }); }, 60);
      }
      return r;
    });
  };
  if (f.value) verifier();
})();
