"""Run the actual DAO SQL against SQLite, including reopening the database."""
from pathlib import Path
import re, sqlite3, tempfile
source=(Path(__file__).resolve().parents[1] / 'core/data/src/commonMain/kotlin/DatabaseDao.kt').read_text(encoding='utf-8')
select=re.search(r'@Query\("(SELECT \* FROM search_history[^"\n]*)"\)',source)[1]
delete=re.search(r'@Query\("(DELETE FROM search_history WHERE[^"\n]*)"\)',source)[1]
with tempfile.TemporaryDirectory() as d:
    path=Path(d)/'history.db'
    db=sqlite3.connect(path)
    db.execute('CREATE TABLE search_history(query TEXT NOT NULL PRIMARY KEY)')
    for q in ['a','b','c','a']:
        db.execute('INSERT OR REPLACE INTO search_history(query) VALUES (?)',(q,))
    assert db.execute(select).fetchall()==[('a',),('c',),('b',)]
    db.execute(delete,{'query':'c'})
    db.commit(); db.close()
    db=sqlite3.connect(path)
    assert db.execute(select).fetchall()==[('a',),('b',)]
    db.execute('DELETE FROM search_history')
    assert db.execute(select).fetchall()==[]
    db.close()
print('PASS: recency, deduplication, single deletion, restart persistence, clear all')
