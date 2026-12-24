<script>
  import { Search, Bookmark } from 'lucide-svelte';
  import { DOA_CATEGORIES, DUAS } from '../lib/duas.js';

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
</div>

<style>
  .doa-page {
    padding: 16px 16px 96px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  h2 {
    font-size: 21px;
    font-weight: 800;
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
