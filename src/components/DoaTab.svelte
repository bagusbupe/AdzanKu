<script>
  import { Search, Bookmark } from 'lucide-svelte';
  import { DOA_CATEGORIES, DUAS } from '../lib/duas.js';
  import { YASIN_VERSES } from '../lib/yasin.js';
  import { TAHLIL_ITEMS } from '../lib/tahlil.js';

  let subTab = $state('doa'); // 'doa' | 'yasin' | 'tahlil'
  let search = $state('');
  let activeCategory = $state('Semua');
  let bookmarks = $state(JSON.parse(localStorage.getItem('doa_bookmarks') || '[]'));

  function toggleBookmark(id) {
    if (bookmarks.includes(id)) {
      bookmarks = bookmarks.filter((b) => b !== id);
    } else {
      bookmarks = [...bookmarks, id];
    }
    localStorage.setItem('doa_bookmarks', JSON.stringify(bookmarks));
  }

  let filteredDuas = $derived.by(() => {
    const q = search.trim().toLowerCase();
    return DUAS.filter((d) => {
      const matchCat = activeCategory === 'Semua' || d.category === activeCategory;
      const matchText =
        !q ||
        d.title.toLowerCase().includes(q) ||
        d.latin.toLowerCase().includes(q) ||
        d.translation.toLowerCase().includes(q);
      return matchCat && matchText;
    });
  });
</script>

<div class="doa-page">
  <div class="seg-control">
    <button
      class={subTab === 'doa' ? 'seg-btn active' : 'seg-btn'}
      onclick={() => (subTab = 'doa')}
    >
      Doa Harian
    </button>
    <button
      class={subTab === 'yasin' ? 'seg-btn active' : 'seg-btn'}
      onclick={() => (subTab = 'yasin')}
    >
      Surah Yasin
    </button>
    <button
      class={subTab === 'tahlil' ? 'seg-btn active' : 'seg-btn'}
      onclick={() => (subTab = 'tahlil')}
    >
      Tahlil
    </button>
  </div>

  {#if subTab === 'doa'}
    <h2>Kumpulan Doa Harian</h2>

    <div class="search-box">
      <Search size={17} color="var(--text-muted)" />
      <input type="text" bind:value={search} placeholder="Cari doa (tidur, makan, adzan...)" />
    </div>

    <div class="chips">
      {#each DOA_CATEGORIES as cat}
        <button
          class={activeCategory === cat ? 'chip active' : 'chip'}
          onclick={() => (activeCategory = cat)}
        >
          {cat}
        </button>
      {/each}
    </div>

    <div class="doa-list">
      {#each filteredDuas as doa (doa.id)}
        <div class="doa-card">
          <div class="doa-head">
            <div>
              <div class="doa-title">{doa.title}</div>
              <div class="doa-meta">{doa.category} • {doa.source}</div>
            </div>
            <button
              class={bookmarks.includes(doa.id) ? 'bm-btn saved' : 'bm-btn'}
              onclick={() => toggleBookmark(doa.id)}
              title="Simpan Doa"
            >
              <Bookmark size={18} fill={bookmarks.includes(doa.id) ? 'var(--gold)' : 'none'} />
            </button>
          </div>

          <div class="arabic" dir="rtl">{doa.arabic}</div>
          <div class="latin">{doa.latin}</div>
          <div class="translation">"{doa.translation}"</div>
        </div>
      {/each}
    </div>
  {:else if subTab === 'yasin'}
    <div class="surah-header">
      <h2>Surah Yasin (يس)</h2>
      <p>83 Ayat • Makkiyyah</p>
    </div>

    <div class="bismillah" dir="rtl">بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ</div>

    <div class="doa-list">
      {#each YASIN_VERSES as verse (verse.n)}
        <div class="doa-card">
          <div class="verse-badge">Ayat {verse.n}</div>
          <div class="arabic" dir="rtl">{verse.ar}</div>
          <div class="latin">{verse.tr}</div>
          <div class="translation">{verse.id}</div>
        </div>
      {/each}
    </div>
  {:else}
    <div class="surah-header">
      <h2>Bacaan Tahlil &amp; Doa Arwah</h2>
      <p>Urutan bacaan tahlil lengkap</p>
    </div>

    <div class="doa-list">
      {#each TAHLIL_ITEMS as item (item.id)}
        <div class="doa-card">
          <div class="doa-title">{item.id}. {item.title}</div>
          <div class="arabic" dir="rtl">{item.arabic}</div>
          <div class="latin">{item.latin}</div>
          <div class="translation">"{item.translation}"</div>
        </div>
      {/each}
    </div>
  {/if}
</div>

<style>
  .doa-page {
    padding: 16px 16px 96px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .seg-control {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    background: var(--surface-2);
    border: 1px solid var(--border);
    border-radius: 14px;
    padding: 4px;
    gap: 4px;
  }

  .seg-btn {
    padding: 9px 6px;
    border-radius: 10px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-muted);
    transition: all 0.2s ease;
  }

  .seg-btn.active {
    background: var(--surface);
    color: var(--primary-text);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
  }

  h2 {
    font-size: 21px;
    font-weight: 800;
  }

  .surah-header p {
    font-size: 13px;
    color: var(--text-muted);
    margin-top: 2px;
  }

  .bismillah {
    font-family: 'Amiri', 'Traditional Arabic', serif;
    font-size: 26px;
    text-align: center;
    padding: 14px;
    background: var(--primary-soft);
    color: var(--primary-text);
    border-radius: 16px;
  }

  .verse-badge {
    align-self: flex-start;
    font-size: 11px;
    font-weight: 700;
    padding: 3px 10px;
    border-radius: 999px;
    background: var(--primary-soft);
    color: var(--primary-text);
  }

  .search-box {
    display: flex;
    align-items: center;
    gap: 10px;
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 14px;
    padding: 11px 14px;
  }

  .search-box input {
    flex: 1;
    background: none;
    border: none;
    outline: none;
    color: var(--text);
    font-size: 14px;
  }

  .chips {
    display: flex;
    gap: 8px;
    overflow-x: auto;
    padding-bottom: 4px;
    scrollbar-width: none;
  }

  .chip {
    white-space: nowrap;
    padding: 7px 14px;
    border-radius: 999px;
    background: var(--surface);
    border: 1px solid var(--border);
    font-size: 12px;
    font-weight: 600;
    color: var(--text-muted);
  }

  .chip.active {
    background: var(--primary);
    border-color: var(--primary);
    color: #fff;
  }

  .doa-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .doa-card {
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    border-radius: 20px;
    padding: 16px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .doa-head {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 10px;
  }

  .doa-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--primary-text);
  }

  .doa-meta {
    font-size: 11px;
    color: var(--text-muted);
    margin-top: 2px;
  }

  .bm-btn {
    color: var(--text-muted);
    padding: 4px;
  }

  .bm-btn.saved {
    color: var(--gold);
  }

  .arabic {
    font-family: 'Amiri', 'Traditional Arabic', serif;
    font-size: 25px;
    line-height: 1.95;
    text-align: right;
    font-weight: 400;
    padding: 8px 0;
  }

  .latin {
    font-size: 13px;
    font-style: italic;
    color: var(--primary-text);
    line-height: 1.5;
  }

  .translation {
    font-size: 13px;
    line-height: 1.55;
    color: var(--text);
  }
</style>
