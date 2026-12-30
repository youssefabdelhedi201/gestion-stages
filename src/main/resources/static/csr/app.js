// Client CSR : le navigateur construit les pages a partir du JSON de l'API REST.
const vue = document.getElementById('vue');
const message = document.getElementById('message');

// Compte connecte, lu au demarrage : { email, role, personneId, csrf }
let moi = null;

// ---------- appels HTTP ----------
async function api(url, method = 'GET', body) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (method !== 'GET') headers['X-CSRF-TOKEN'] = moi.csrf; // sans ce jeton, le serveur refuse la modification
  const res = await fetch('/api' + url, { method, headers, body: body ? JSON.stringify(body) : undefined });
  if (res.status === 401) location.href = '/connexion'; // session terminee
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.detail || 'Erreur ' + res.status);
  return data;
}

function afficherMessage(texte, erreur) {
  message.textContent = texte;
  message.className = 'flash' + (erreur ? ' erreur' : '');
  message.hidden = false;
}

// ---------- affichage en francais (l'API garde ses codes et ses dates ISO) ----------
const STATUTS = {
  A_VENIR: 'À venir', EN_COURS: 'En cours', TERMINE: 'Terminé',
  DECLAREE: 'En attente', VALIDEE: 'Validée', REFUSEE: 'Refusée'
};
const statut = code => STATUTS[code] ?? code;

// '2026-12-29' -> '29/12/2026' ; '2026-12-29T10:00:00' -> '29/12/2026 10:00'
function dateFr(iso) {
  if (!iso) return '';
  const [jour, heure] = iso.split('T');
  return jour.split('-').reverse().join('/') + (heure ? ' ' + heure.slice(0, 5) : '');
}

// ---------- petits outils DOM (textContent : pas d'injection HTML) ----------
function el(tag, attrs = {}, ...enfants) {
  const n = document.createElement(tag);
  Object.entries(attrs).forEach(([k, v]) => k.startsWith('on') ? n[k] = v : n.setAttribute(k, v));
  n.append(...enfants.filter(e => e !== null && e !== undefined));
  return n;
}

const bouton = (texte, action, classe = '') => el('button', { type: 'button', class: classe, onclick: action }, texte);

function table(colonnes, lignes, actions) {
  if (!lignes.length) return el('p', {}, 'Aucun élément.');
  return el('table', {},
    el('thead', {}, el('tr', {}, ...colonnes.map(c => el('th', {}, c[0])), actions ? el('th') : null)),
    el('tbody', {}, ...lignes.map(l => el('tr', {},
      ...colonnes.map(c => el('td', {}, c[1](l) ?? '')),
      actions ? el('td', {}, ...actions(l)) : null))));
}

// champs : [nom, libelle, type, options]
function formulaire(champs, valider, valeurs = {}, titreBouton = 'Enregistrer') {
  const form = el('form', { class: 'carte' });
  for (const [nom, libelle, type = 'text', options] of champs) {
    let input;
    if (type === 'select') {
      input = el('select', { name: nom }, ...options.map(([v, t]) => el('option', { value: v }, t)));
    } else if (type === 'textarea') {
      input = el('textarea', { name: nom });
    } else {
      input = el('input', { name: nom, type });
    }
    if (valeurs[nom] !== undefined && valeurs[nom] !== null) input.value = valeurs[nom];
    form.append(el('label', {}, libelle, input));
  }
  form.append(el('button', { type: 'submit' }, titreBouton));
  form.onsubmit = e => {
    e.preventDefault();
    const donnees = Object.fromEntries(new FormData(form));
    Object.keys(donnees).forEach(k => { if (donnees[k] === '') donnees[k] = null; });
    executer(() => valider(donnees));
  };
  return form;
}

// Ouvre une page (mode edition) en affichant l'erreur eventuelle.
const ouvrir = page => page().catch(e => afficherMessage(e.message, true));

// Execute une action, affiche le resultat puis redessine la page.
async function executer(action) {
  try {
    await action();
    afficherMessage('Opération réussie');
    await afficher();
  } catch (e) {
    afficherMessage(e.message, true);
    return false;
  }
  return true;
}

// ---------- administrateur ----------
const RESSOURCES = {
  etudiants: {
    titre: 'Étudiants',
    champs: [['matricule', 'Matricule'], ['nom', 'Nom'], ['prenom', 'Prénom'], ['email', 'Email', 'email'], ['filiere', 'Filière']]
  },
  enseignants: {
    titre: 'Enseignants',
    champs: [['nom', 'Nom'], ['prenom', 'Prénom'], ['email', 'Email', 'email'], ['departement', 'Département']]
  },
  entreprises: {
    titre: 'Entreprises',
    champs: [['nom', 'Nom'], ['secteur', 'Secteur'], ['ville', 'Ville'], ['email', 'Email', 'email'], ['telephone', 'Téléphone']]
  }
};

async function pageRessource(cle, edition) {
  const { titre, champs } = RESSOURCES[cle];
  const lignes = await api('/' + cle);
  const colonnes = champs.map(([nom, libelle]) => [libelle, l => l[nom]]);

  if (cle === 'etudiants') {
    const enseignants = await api('/enseignants');
    colonnes.push(['Encadrant', l => {
      const s = el('select', {}, el('option', { value: '' }, '(aucun)'),
        ...enseignants.map(p => el('option', { value: p.id }, p.prenom + ' ' + p.nom)));
      s.value = l.encadrantId ?? '';
      s.onchange = async () => {
        const ok = await executer(() => api(`/etudiants/${l.id}/encadrant`, 'PUT', { enseignantId: s.value || null }));
        if (!ok) s.value = l.encadrantId ?? ''; // echec : on remet l'ancienne valeur
      };
      return s;
    }]);
  }

  const form = formulaire(champs, d => edition ? api(`/${cle}/${edition.id}`, 'PUT', d) : api('/' + cle, 'POST', d), edition || {});
  vue.replaceChildren(
    el('h1', {}, titre),
    table(colonnes, lignes, l => [
      bouton('Modifier', () => ouvrir(() => pageRessource(cle, l))),
      bouton('Supprimer', () => confirm('Supprimer ?') && executer(() => api(`/${cle}/${l.id}`, 'DELETE')), 'danger')
    ]),
    el('h2', {}, edition ? 'Modifier' : 'Ajouter'), form,
    edition ? bouton('Annuler', () => afficher()) : '');
}

async function pageStages(edition) {
  const [stages, etudiants, entreprises] = await Promise.all([api('/stages'), api('/etudiants'), api('/entreprises')]);
  const champs = [
    ['sujet', 'Sujet'], ['description', 'Description', 'textarea'],
    ['dateDebut', 'Début', 'date'], ['dateFin', 'Fin', 'date'],
    ['etudiantId', 'Étudiant', 'select', etudiants.map(e => [e.id, e.prenom + ' ' + e.nom])],
    ['entrepriseId', 'Entreprise', 'select', entreprises.map(e => [e.id, e.nom])]
  ];
  vue.replaceChildren(
    el('h1', {}, 'Stages'),
    table([['Sujet', s => s.sujet], ['Étudiant', s => s.etudiant], ['Entreprise', s => s.entreprise],
           ['Encadrant', s => s.encadrant], ['Début', s => dateFr(s.dateDebut)], ['Fin', s => dateFr(s.dateFin)], ['Statut', s => statut(s.statut)]],
      stages, s => [
        bouton('Modifier', () => ouvrir(() => pageStages(s))),
        bouton('Supprimer', () => confirm('Supprimer ce stage et son suivi ?') && executer(() => api('/stages/' + s.id, 'DELETE')), 'danger')
      ]),
    el('h2', {}, edition ? 'Modifier' : 'Ajouter'),
    formulaire(champs, d => edition ? api('/stages/' + edition.id, 'PUT', d) : api('/stages', 'POST', d), edition || {}),
    edition ? bouton('Annuler', () => afficher()) : '');
}

async function pageStats() {
  const s = await api('/statistiques');
  const bloc = (titre, objet, libelle = l => l) => el('div', { class: 'carte' }, el('h2', {}, titre),
    table([['Libellé', l => libelle(l[0])], ['Stages', l => l[1]]], Object.entries(objet)));
  vue.replaceChildren(
    el('h1', {}, 'Statistiques'),
    el('p', {}, `${s.totalStages} stage(s) · ${s.etudiantsSansEncadrant} étudiant(s) sans encadrant · ${s.etapesEnAttente} étape(s) en attente`),
    bloc('Par statut', s.parStatut, statut), bloc('Par entreprise', s.parEntreprise), bloc('Par encadrant', s.parEncadrant));
}

// ---------- espaces enseignant et etudiant ----------
const etat = { stage: null, reunion: null };

// L'identite vient du compte connecte, plus d'une liste. Le serveur refuse l'id d'une autre personne.
async function pageEspace() {
  const enseignant = moi.role === 'ENSEIGNANT';
  const base = (enseignant ? '/enseignants/' : '/etudiants/') + moi.personneId;
  const contenu = [el('h1', {}, enseignant ? 'Mon espace enseignant' : 'Mon espace étudiant')];
  if (enseignant) {
    const affectes = await api(base + '/etudiants');
    contenu.push(el('h2', {}, 'Étudiants affectés'),
      table([['Matricule', e => e.matricule], ['Nom', e => e.prenom + ' ' + e.nom], ['Email', e => e.email]], affectes));
  }
  const stages = await api(base + '/stages');
  contenu.push(el('h2', {}, 'Stages'),
    table([['Sujet', s => s.sujet], ['Étudiant', s => s.etudiant], ['Entreprise', s => s.entreprise], ['Statut', s => statut(s.statut)]],
      stages, s => [bouton('Suivi', () => { etat.stage = s.id; etat.reunion = null; afficher(); })]));
  if (!stages.some(s => s.id === etat.stage)) etat.stage = null; // stage supprime ou reaffecte
  if (etat.stage) contenu.push(...await blocSuivi(enseignant, base, etat));
  vue.replaceChildren(...contenu);
}

// prompt() renvoie null si l'utilisateur annule : on ne fait alors rien.
function evaluer(base, etapeId, valider) {
  const commentaire = prompt(valider ? 'Commentaire' : 'Motif du refus');
  if (commentaire === null) return;
  executer(() => api(`${base}/etapes/${etapeId}`, 'PUT', { valider, commentaire }));
}

async function blocSuivi(enseignant, base, etat) {
  const stageId = etat.stage;
  const s = await api(`${base}/stages/${stageId}`);
  const url = `${base}/stages/${stageId}`;
  const lien = l => el('a', { href: l.lien, target: '_blank', rel: 'noopener' }, l.titre);
  const blocs = [
    el('h2', {}, 'Suivi : ' + s.stage.sujet),
    el('p', {}, `${s.stage.entreprise} · du ${dateFr(s.stage.dateDebut)} au ${dateFr(s.stage.dateFin)} · encadrant : ${s.stage.encadrant ?? 'aucun'} · avancement validé : ${s.avancement}%`),

    el('h3', {}, 'Étapes de progression'),
    table([['Titre', e => e.titre], ['Travaux', e => e.travaux], ['%', e => e.pourcentage], ['Statut', e => statut(e.statut)], ['Commentaire', e => e.commentaire]],
      s.etapes, enseignant ? e => e.statut !== 'DECLAREE' ? [] : [
        bouton('Valider', () => evaluer(base, e.id, true)),
        bouton('Refuser', () => evaluer(base, e.id, false), 'danger')
      ] : null),

    el('h3', {}, 'Réunions'),
    table([['Date', r => dateFr(r.dateHeure)], ['Lieu', r => r.lieu], ['Ordre du jour', r => r.ordreDuJour], ['Compte rendu', r => r.compteRendu]],
      s.reunions, enseignant ? r => [
        bouton('Modifier', () => { etat.reunion = r; afficher(); }),
        bouton('Supprimer', () => confirm('Supprimer cette réunion ?') && executer(() => api(`${base}/reunions/${r.id}`, 'DELETE')), 'danger')
      ] : null),

    el('h3', {}, 'Observations'),
    table([['Date', o => dateFr(o.date)], ['Observation', o => o.contenu], ['Recommandation', o => o.recommandation]], s.observations),

    el('h3', {}, 'Livrables'),
    table([['Titre', lien], ['Description', l => l.description], ['Déposé le', l => dateFr(l.dateDepot)]], s.livrables)
  ];

  if (enseignant) {
    blocs.push(
      ...formulaireReunion(base, url, etat),
      el('h3', {}, 'Ajouter une observation'),
      formulaire([['contenu', 'Observation', 'textarea'], ['recommandation', 'Recommandation', 'textarea']],
        d => api(url + '/observations', 'POST', d)));
  } else {
    blocs.push(
      el('h3', {}, 'Déclarer un avancement'),
      formulaire([['titre', 'Titre'], ['travaux', 'Travaux réalisés', 'textarea'], ['pourcentage', 'Pourcentage', 'number']],
        d => api(url + '/etapes', 'POST', d)),
      el('h3', {}, 'Déposer un livrable'),
      formulaire([['titre', 'Titre'], ['lien', 'Lien (https://...)', 'url'], ['description', 'Description']],
        d => api(url + '/livrables', 'POST', d)));
  }
  return blocs;
}

// Planifier une reunion, ou modifier celle choisie dans le tableau (etat.reunion).
function formulaireReunion(base, url, etat) {
  const r = etat.reunion;
  const champs = [['dateHeure', 'Date et heure', 'datetime-local'], ['lieu', 'Lieu'], ['ordreDuJour', 'Ordre du jour']];
  if (!r) {
    return [el('h3', {}, 'Planifier une réunion'), formulaire(champs, d => api(url + '/reunions', 'POST', d))];
  }
  champs.push(['compteRendu', 'Compte rendu', 'textarea']);
  return [
    el('h3', {}, 'Modifier la réunion'),
    formulaire(champs, async d => {
      await api(`${base}/reunions/${r.id}`, 'PUT', d);
      etat.reunion = null;
    }, { ...r, dateHeure: r.dateHeure.slice(0, 16) }),
    bouton('Annuler', () => { etat.reunion = null; afficher(); })
  ];
}

// ---------- navigation (hash) ----------
async function afficher() {
  const page = location.hash.slice(1) || 'stats';
  try {
    if (moi.role !== 'ADMIN') await pageEspace();
    else if (RESSOURCES[page]) await pageRessource(page);
    else if (page === 'stages') await pageStages();
    else await pageStats();
  } catch (e) {
    afficherMessage(e.message, true);
  }
}

async function deconnecter() {
  await fetch('/deconnexion', { method: 'POST', headers: { 'X-CSRF-TOKEN': moi.csrf } });
  location.href = '/connexion?deconnecte';
}

async function demarrer() {
  try {
    moi = await api('/moi');
  } catch (e) {
    return afficherMessage(e.message, true);
  }
  document.querySelectorAll('[data-role]').forEach(a => { a.hidden = a.dataset.role !== moi.role; });
  document.getElementById('compte').textContent = moi.email;
  document.getElementById('deconnexion').onclick = deconnecter;
  // Docker : ce client est seul sur le port 8081, l interface SSR est sur le port 8080
  if (location.port === '8081') document.getElementById('ssr').href = `http://${location.hostname}:8080/`;
  window.addEventListener('hashchange', () => { message.hidden = true; afficher(); });
  await afficher();
}
demarrer();
