/**
 * Huruf Finance — ringkasan keuangan untuk tab Finance di launcher Huruf.
 *
 * Membaca 3 spreadsheet (dbkeuangan, dbtabungan, dbhanggarstudio) dengan rumus yang sama
 * dengan Dashboard Hanggar Studio, lalu mengirim ringkasannya sebagai JSON.
 * Hanya membaca; tidak mengubah isi sheet. Ringkasan hanya dikirim kalau URL membawa
 * kunci rahasia yang benar (?k=...).
 *
 * Cara pasang (sekali):
 *  1. Buka https://script.google.com → Proyek baru → tempel seluruh isi file ini ke Code.gs → Simpan.
 *  2. Pilih fungsi "buatKunci" di atas → Jalankan → izinkan akses. Lihat Log eksekusi: salin URL-nya nanti.
 *  3. Terapkan → Deployment baru → Jenis: Aplikasi web.
 *     Jalankan sebagai: Saya. Yang memiliki akses: Siapa saja. → Terapkan → salin URL aplikasi web.
 *  4. Jalankan "buatKunci" lagi kalau perlu melihat kunci; tempel  URL_APLIKASI_WEB?k=KUNCI
 *     ke Huruf → Pengaturan → Finance → Tautan.
 *  Untuk mengganti kunci (misalnya tautannya bocor): jalankan "gantiKunci", lalu perbarui tautan di Huruf.
 */

var FILES = {
  // ID ada di URL sheet: https://docs.google.com/spreadsheets/d/<ID>/edit
  keu: 'ISI_ID_SHEET_DBKEUANGAN',
  tab: 'ISI_ID_SHEET_DBTABUNGAN',
  studio: 'ISI_ID_SHEET_DBHANGGARSTUDIO',
};

// ---------- kunci ----------

function buatKunci() {
  var p = PropertiesService.getScriptProperties();
  var k = p.getProperty('KUNCI');
  if (!k) { k = Utilities.getUuid().replace(/-/g, ''); p.setProperty('KUNCI', k); }
  // memastikan izin baca spreadsheet sudah diberikan
  Object.keys(FILES).forEach(function (n) { SpreadsheetApp.openById(FILES[n]).getName(); });
  Logger.log('Kunci: ' + k);
  Logger.log('Tempel ke Huruf: <URL aplikasi web>?k=' + k);
}

function gantiKunci() {
  PropertiesService.getScriptProperties().deleteProperty('KUNCI');
  buatKunci();
}

function doGet(e) {
  var k = PropertiesService.getScriptProperties().getProperty('KUNCI');
  if (!k || !e || !e.parameter || e.parameter.k !== k) return json({ error: 'kunci salah' });
  try {
    return json(ringkasan(new Date()));
  } catch (err) {
    return json({ error: String(err && err.message || err) });
  }
}

function json(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}

// ---------- membaca sheet ----------

var TZ = null;
function tz() { return TZ || (TZ = Session.getScriptTimeZone()); }

function str(v) { return v == null ? '' : String(v).trim(); }
function num(v) {
  if (typeof v === 'number') return v;
  if (v == null || v === '') return 0;
  return Number(String(v).replace(/[^\d-]/g, '')) || 0;
}
var MON = { januari: 0, january: 0, februari: 1, february: 1, maret: 2, march: 2, april: 3, mei: 4, may: 4,
  juni: 5, june: 5, juli: 6, july: 6, agustus: 7, august: 7, september: 8, oktober: 9, october: 9,
  november: 10, desember: 11, december: 11 };

/** Tanggal → 'yyyy-MM-dd' (atau '' kalau kosong / tidak terbaca). */
function toDate(v) {
  if (v == null || v === '') return '';
  if (Object.prototype.toString.call(v) === '[object Date]') {
    if (isNaN(v.getTime()) || v.getFullYear() < 1990) return '';
    return Utilities.formatDate(v, tz(), 'yyyy-MM-dd');
  }
  var s = String(v).trim(), m;
  if ((m = s.match(/^(\d{1,2})[\/\-.](\d{1,2})[\/\-.](\d{4})/))) return ymd(+m[3], +m[2] - 1, +m[1]);
  if ((m = s.match(/^(\d{1,2})\s+([A-Za-z]+)\s+(\d{4})/)) && MON[m[2].toLowerCase()] != null) return ymd(+m[3], MON[m[2].toLowerCase()], +m[1]);
  if ((m = s.match(/^(\d{4})-(\d{2})-(\d{2})/))) return ymd(+m[1], +m[2] - 1, +m[3]);
  return '';
}
function ymd(y, m, d) { return y + '-' + ('0' + (m + 1)).slice(-2) + '-' + ('0' + d).slice(-2); }

function toTime(v) {
  if (v == null || v === '') return '';
  if (Object.prototype.toString.call(v) === '[object Date]') return Utilities.formatDate(v, tz(), 'HH.mm');
  if (typeof v === 'number') { var t = Math.round((v % 1) * 1440); return ('0' + Math.floor(t / 60)).slice(-2) + '.' + ('0' + t % 60).slice(-2); }
  var m = String(v).match(/(\d{1,2})[.:](\d{2})/);
  return m ? ('0' + m[1]).slice(-2) + '.' + m[2] : '';
}

/** Baris-baris sebuah sheet sebagai objek; judul kolom = baris pertama yang memuat [keyCol]. */
function table(ss, name, keyCol) {
  var sh = ss.getSheetByName(name);
  if (!sh) return [];
  var rows = sh.getDataRange().getValues();
  var hi = -1;
  for (var i = 0; i < rows.length && hi < 0; i++) {
    if (rows[i].some(function (c) { return str(c).toLowerCase() === keyCol; })) hi = i;
  }
  if (hi < 0) return [];
  var h = rows[hi].map(function (c) { return str(c).toLowerCase(); });
  var ki = h.indexOf(keyCol);
  var out = [];
  for (var r = hi + 1; r < rows.length; r++) {
    if (str(rows[r][ki]) === '') continue;
    var o = {};
    h.forEach(function (k, j) { if (k && !(k in o)) o[k] = rows[r][j]; });
    out.push(o);
  }
  return out;
}
function acct(s) { return str(s).toUpperCase(); }

// ---------- ringkasan (rumus sama dengan dashboard) ----------

function ringkasan(now) {
  var keu = SpreadsheetApp.openById(FILES.keu);
  var tab = SpreadsheetApp.openById(FILES.tab);
  var studio = SpreadsheetApp.openById(FILES.studio);
  return hitung(
    {
      foto: table(keu, 'pemasukan foto', 'id transaksi'),
      nonRutin: table(keu, 'pemasukan non rutin', 'id transaksi'),
      keluar: table(keu, 'pengeluaran', 'id transaksi'),
      mutasi: table(keu, 'mutasi', 'id transaksi'),
      tabungan: table(tab, 'tabungan masuk', 'id transaksi'),
      customer: table(studio, 'customer', 'id customer'),
    },
    Utilities.formatDate(now, tz(), 'yyyy-MM-dd'),
    Utilities.formatDate(now, tz(), "yyyy-MM-dd'T'HH:mm")
  );
}

/** Perhitungan murni dari baris-baris sheet; terpisah supaya bisa diuji di luar Apps Script. */
function hitung(t, today, stamp) {
  var cust = {};
  t.customer.forEach(function (r) { cust[str(r['id customer'])] = { hp: str(r['no hp']), nama: str(r['nama customer']) }; });

  var jobs = t.foto.map(function (r) {
    var total = num(r['harga foto']) + num(r['harga video']) + num(r['chas transport']) + num(r['chas make up']) + num(r['chas dll']) - num(r.diskon);
    var pays = [1, 2, 3].map(function (i) { return { amt: num(r['payment ' + i]), via: acct(r['via ' + i]) }; }).filter(function (p) { return p.amt; });
    var paid = pays.reduce(function (a, p) { return a + p.amt; }, 0);
    return {
      jenis: str(r['jenis transaksi']), date: toDate(r['start date']), t1: toTime(r['start time']), t2: toTime(r['end time']),
      custId: str(r['id customer']), cust: str(r['nama customer']), lok: str(r.avenue),
      cancel: str(r.cancel).toLowerCase() === 'ya', dana: str(r['masuk sebagai']) || 'Operasional Studio',
      total: total, paid: paid, sisa: total - paid, pays: pays,
    };
  }).filter(function (j) { return j.date; });

  var tx = [];
  // pemasukan foto dihitung per tanggal motret, termasuk DP job yang batal (sama dengan AppSheet)
  jobs.forEach(function (j) {
    j.pays.forEach(function (p) { tx.push({ k: 'in', date: j.date, amt: p.amt, cat: 'Foto ' + j.jenis, acc: p.via, dana: j.dana }); });
  });
  t.nonRutin.forEach(function (r) { tx.push({ k: 'in', date: toDate(r['tgl transaksi']), amt: num(r.nominal), cat: str(r['jenis transaksi']), acc: acct(r.via), dana: str(r['masuk sebagai']) }); });
  t.keluar.forEach(function (r) { tx.push({ k: 'out', date: toDate(r['tgl transaksi']), amt: num(r.nominal), cat: str(r['jenis transaksi']), acc: acct(r.via), dana: str(r['ambil dari dana']) }); });
  t.mutasi.forEach(function (r) {
    tx.push({ k: 'mut', date: toDate(r['tgl transaksi']), amt: num(r.nominal), a1: acct(r['via 1']), a2: acct(r['via 2']), d1: str(r['sumber mutasi']), d2: str(r['tujuan mutasi']) });
  });
  t.tabungan.forEach(function (r) {
    tx.push({ k: 'tab', date: toDate(r['tgl transaksi']), amt: num(r.nominal), cat: str(r['jenis tabungan']),
      a1: acct(r['via 2']), a2: acct(r['via 1']), d1: str(r['dari sumber dana']), d2: str(r['jenis tabungan']) });
  });
  tx = tx.filter(function (x) { return x.date; });
  tx.sort(function (a, b) { return a.date < b.date ? 1 : a.date > b.date ? -1 : 0; });

  // saldo per akun dan per dana
  var bank = {}, dana = {};
  function add(o, k, v) { if (k) o[k] = (o[k] || 0) + v; }
  tx.forEach(function (x) {
    if (x.k === 'in') { add(bank, x.acc, x.amt); add(dana, x.dana, x.amt); }
    else if (x.k === 'out') { add(bank, x.acc, -x.amt); add(dana, x.dana, -x.amt); }
    else { add(bank, x.a1, -x.amt); add(bank, x.a2, x.amt); add(dana, x.d1, -x.amt); add(dana, x.d2, x.amt); }
  });

  // masuk/keluar per bulan, kategori per bulan (13 bulan terakhir), job per bulan
  var months = {}, catOut = {}, catIn = {};
  var cutoff = shiftMonth(today.slice(0, 7), -13);
  tx.forEach(function (x) {
    var m = x.date.slice(0, 7);
    if (x.k !== 'in' && x.k !== 'out') return;
    var v = months[m] || (months[m] = [0, 0]);
    v[x.k === 'in' ? 0 : 1] += x.amt;
    if (m >= cutoff) {
      var c = x.k === 'in' ? catIn : catOut;
      var cm = c[m] || (c[m] = {});
      cm[x.cat] = (cm[x.cat] || 0) + x.amt;
    }
  });
  var jobMonths = {};
  jobs.forEach(function (j) {
    var m = j.date.slice(0, 7), v = jobMonths[m] || (jobMonths[m] = [0, 0]);
    v[j.cancel ? 1 : 0]++;
  });

  // jadwal ke depan
  var up = jobs.filter(function (j) { return j.date >= today && !j.cancel; })
    .sort(function (a, b) { return a.date < b.date ? -1 : a.date > b.date ? 1 : a.t1 < b.t1 ? -1 : 1; });

  // tabungan tahun ini per jenis
  var year = today.slice(0, 4), tabYear = {};
  tx.forEach(function (x) { if (x.k === 'tab' && x.date.slice(0, 4) === year) tabYear[x.cat] = (tabYear[x.cat] || 0) + x.amt; });

  return {
    v: 2,
    stamp: stamp,
    today: today,
    months: months,
    jobMonths: jobMonths,
    catOut: topEach(catOut, 8),
    catIn: topEach(catIn, 8),
    bank: sortedPairs(bank),
    dana: sortedPairs(dana),
    tabungan: sortedPairs(tabYear),
    upcoming: up.slice(0, 15).map(function (j) {
      return { date: j.date, t1: j.t1, t2: j.t2, jenis: j.jenis, cust: j.cust, lok: j.lok, total: j.total, paid: j.paid, sisa: j.sisa,
        hp: (cust[j.custId] || {}).hp || '' };
    }),
    upcomingCount: up.length,
    // semua job dari awal bulan lalu sampai ke depan (untuk tanda di kalender beranda)
    jobs: jobs.filter(function (j) { return !j.cancel && j.date >= shiftMonth(today.slice(0, 7), -1) + '-01'; })
      .sort(function (a, b) { return a.date < b.date ? -1 : a.date > b.date ? 1 : a.t1 < b.t1 ? -1 : 1; })
      .slice(0, 120).map(function (j) {
        return { date: j.date, t1: j.t1, t2: j.t2, jenis: j.jenis, cust: j.cust, lok: j.lok, total: j.total, paid: j.paid, sisa: j.sisa };
      }),
    unpaid: up.reduce(function (a, j) { return a + Math.max(0, j.sisa); }, 0),
    mutasi: tx.filter(function (x) { return x.k === 'mut'; }).slice(0, 5).map(function (x) {
      return { date: x.date, from: x.d1, to: x.d2, a1: x.a1, a2: x.a2, amt: x.amt };
    }),
  };
}

function shiftMonth(ym, d) {
  var y = +ym.slice(0, 4), m = +ym.slice(5, 7) - 1 + d;
  y += Math.floor(m / 12); m = ((m % 12) + 12) % 12;
  return y + '-' + ('0' + (m + 1)).slice(-2);
}
function sortedPairs(o) {
  return Object.keys(o).filter(function (k) { return k && Math.round(o[k]) !== 0; })
    .map(function (k) { return [k, Math.round(o[k])]; })
    .sort(function (a, b) { return b[1] - a[1]; });
}
function topEach(o, n) {
  var r = {};
  Object.keys(o).forEach(function (m) { r[m] = sortedPairs(o[m]).slice(0, n); });
  return r;
}

// untuk uji di Node (tidak berpengaruh di Apps Script)
if (typeof module !== 'undefined') module.exports = { hitung: hitung, toTime: toTime, num: num };
