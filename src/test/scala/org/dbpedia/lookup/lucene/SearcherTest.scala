package org.dbpedia.lookup.lucene

import org.scalatest.FunSuite
import org.scalatest.BeforeAndAfterAll
import org.apache.lucene.search._
import org.dbpedia.lookup.TestUtils

/**
 * Integration test for Searcher class.
 */
class SearcherTest extends FunSuite with BeforeAndAfterAll {

  val tmpDir = TestUtils.tempDirectory

  override def beforeAll() {
    Indexer.main(Array(tmpDir.toString, "src/test/resources/redirects.nt", "src/test/resources/data.nt"))
  }

  override def afterAll() {
    tmpDir.delete
  }

  test("KeywordSearch with schema:City produces correct TermQuery") {
    val searcher = new Searcher(tmpDir)
    try {
      // Sending a lookup using QueryClass=schema:City and QueryString=Berlin
      val bq = searcher.getQuery("Berlin", "schema:City").asInstanceOf[BooleanQuery]
      val clauses = bq.getClauses()
      
      val classClause = clauses.find(c => {
          c.getQuery.isInstanceOf[TermQuery] && 
          c.getQuery.asInstanceOf[TermQuery].getTerm.field == LuceneConfig.Fields.CLASS
      })
      
      assert(classClause.isDefined, "Produced Lucene query should contain a TermQuery on the CLASS field")
      val termQuery = classClause.get.getQuery.asInstanceOf[TermQuery]
      assert(termQuery.getTerm.text == "http://schema.org/City", "CLASS TermQuery should use http://schema.org/City")
      assert(classClause.get.getOccur == BooleanClause.Occur.MUST, "CLASS TermQuery should be a MUST clause")
      
      // Also verify it returns the expected result (Berlin has http://schema.org/City in data.nt)
      val results = searcher.keywordSearch("Berlin", "schema:City")
      assert(results.exists(_.uri == "http://dbpedia.org/resource/Berlin"), "Search for Berlin with schema:City should return the Berlin resource")
    } finally {
      searcher.close()
    }
  }

  test("yago: prefix branch is present but cannot be fully validated with current fixtures") {
    // Current test fixtures (data.nt) lack yago classes, so we can only validate the constructed Lucene query.
    val searcher = new Searcher(tmpDir)
    try {
        val bq = searcher.getQuery("Berlin", "yago:City").asInstanceOf[BooleanQuery]
        val clauses = bq.getClauses()
        val classClause = clauses.find(c => {
            c.getQuery.isInstanceOf[TermQuery] && 
            c.getQuery.asInstanceOf[TermQuery].getTerm.field == LuceneConfig.Fields.CLASS
        })
        assert(classClause.isDefined, "Produced Lucene query should contain a TermQuery on the CLASS field for yago:City")
        val termQuery = classClause.get.getQuery.asInstanceOf[TermQuery]
        assert(termQuery.getTerm.text == "http://dbpedia.org/class/yago/City", "CLASS TermQuery should use http://dbpedia.org/class/yago/City for yago:City")
    } finally {
        searcher.close()
    }
  }

}
