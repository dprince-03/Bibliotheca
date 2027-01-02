package org.bibliotheca.books.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.books.application.BookStore;
import org.bibliotheca.books.domain.Accessibility;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.BookFormat;
import org.bibliotheca.books.domain.BookStatus;
import org.bibliotheca.books.domain.Contributor;
import org.bibliotheca.books.domain.FormatType;
import org.bibliotheca.books.domain.Isbn;
import org.bibliotheca.books.domain.Rights;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
class JdbcBooks implements BookStore {

  private static final String SELECT =
      "select b.*, r.public_domain, r.territories from books b join book_rights r on r.book_id ="
          + " b.id where ";

  private static final ObjectMapper JSON = new ObjectMapper();

  private final JdbcClient jdbc;

  JdbcBooks(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<SavedBook> list(UUID tenantId, Filter filter, UUID beforeOrNull, int limit) {
    List<Row> rows =
        jdbc.sql(
                SELECT
                    + "b.tenant_id = :tenant"
                    + " and (:status::text is null or b.status = :status)"
                    + " and (:isbn::text is null or exists (select 1 from book_formats f"
                    + " where f.book_id = b.id and f.isbn = :isbn))"
                    + " and (:title::text is null or b.title ilike :title)"
                    + " and (:before::uuid is null or b.id < :before)"
                    + " order by b.id desc limit :limit")
            .param("tenant", tenantId)
            .param("status", filter.status() == null ? null : filter.status().code(), Types.VARCHAR)
            .param("isbn", filter.isbn() == null ? null : filter.isbn().digits(), Types.VARCHAR)
            .param("title", contains(filter.titlePart()), Types.VARCHAR)
            .param("before", beforeOrNull, Types.OTHER)
            .param("limit", limit)
            .query(Row::read)
            .list();
    return complete(rows);
  }

  /** The part as it is: what LIKE reads as a pattern is taken literally. */
  private static String contains(String part) {
    return part == null
        ? null
        : "%" + part.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }

  @Override
  public Optional<SavedBook> find(UUID id) {
    return complete(jdbc.sql(SELECT + "b.id = ?").param(id).query(Row::read).list()).stream()
        .findFirst();
  }

  @Override
  public Optional<SavedBook> lock(UUID tenantId, UUID id) {
    return complete(
            jdbc.sql(SELECT + "b.tenant_id = ? and b.id = ? for update of b")
                .param(tenantId)
                .param(id)
                .query(Row::read)
                .list())
        .stream()
        .findFirst();
  }

  @Override
  public void create(UUID tenantId, UUID id, BookDetails details, List<BookFormat> formats) {
    bind(
            "insert into books (id, tenant_id, title, subtitle, language, description, age_rating,"
                + " subjects, accessibility) values (:id, :tenant, :title, :subtitle, :language,"
                + " :description, :age, :subjects, :accessibility::jsonb)",
            tenantId,
            id,
            details)
        .update();
    jdbc.sql(
            "insert into book_rights (book_id, tenant_id, public_domain, territories)"
                + " values (:id, :tenant, :public, :territories)")
        .param("id", id)
        .param("tenant", tenantId)
        .param("public", details.rights().publicDomain())
        .param("territories", details.rights().territories().toArray(String[]::new))
        .update();
    parts(tenantId, id, details, formats);
  }

  @Override
  public void replace(UUID tenantId, UUID id, BookDetails details, List<BookFormat> formats) {
    bind(
            "update books set title = :title, subtitle = :subtitle, language = :language,"
                + " description = :description, age_rating = :age, subjects = :subjects,"
                + " accessibility = :accessibility::jsonb, version = version + 1, updated_at = now()"
                + " where tenant_id = :tenant and id = :id",
            tenantId,
            id,
            details)
        .update();
    jdbc.sql(
            "update book_rights set public_domain = :public, territories = :territories"
                + " where tenant_id = :tenant and book_id = :id")
        .param("id", id)
        .param("tenant", tenantId)
        .param("public", details.rights().publicDomain())
        .param("territories", details.rights().territories().toArray(String[]::new))
        .update();
    // Nothing in this database points at a format by its row, so they are written again. Their
    // IDs stay. It also lets two formats swap ISBNs.
    for (String table : List.of("book_formats", "book_contributors")) {
      jdbc.sql("delete from " + table + " where tenant_id = ? and book_id = ?")
          .param(tenantId)
          .param(id)
          .update();
    }
    parts(tenantId, id, details, formats);
  }

  private JdbcClient.StatementSpec bind(String sql, UUID tenantId, UUID id, BookDetails details) {
    return jdbc.sql(sql)
        .param("id", id)
        .param("tenant", tenantId)
        .param("title", details.title())
        .param("subtitle", details.subtitle(), Types.VARCHAR)
        .param("language", details.language(), Types.VARCHAR)
        .param("description", details.description(), Types.VARCHAR)
        .param("age", details.ageRating(), Types.SMALLINT)
        .param("subjects", details.subjects().toArray(String[]::new))
        .param("accessibility", JSON.writeValueAsString(details.accessibility()));
  }

  private void parts(UUID tenantId, UUID id, BookDetails details, List<BookFormat> formats) {
    int position = 0;
    for (BookFormat f : formats) {
      jdbc.sql(
              "insert into book_formats (id, tenant_id, book_id, position, format, isbn)"
                  + " values (:id, :tenant, :book, :position, :format, :isbn)")
          .param("id", f.id())
          .param("tenant", tenantId)
          .param("book", id)
          .param("position", position++)
          .param("format", f.type().code())
          .param("isbn", f.isbn() == null ? null : f.isbn().digits(), Types.VARCHAR)
          .update();
    }
    position = 0;
    for (Contributor c : details.contributors()) {
      jdbc.sql(
              "insert into book_contributors (tenant_id, book_id, position, name, role)"
                  + " values (:tenant, :book, :position, :name, :role)")
          .param("tenant", tenantId)
          .param("book", id)
          .param("position", position++)
          .param("name", c.name())
          .param("role", c.role().code())
          .update();
    }
  }

  @Override
  public void status(UUID tenantId, UUID id, BookStatus status, Instant now) {
    jdbc.sql(
            "update books set status = :status, published_at = coalesce(published_at, :now),"
                + " version = version + 1, updated_at = now() where tenant_id = :tenant and id = :id")
        .param("status", status.code())
        .param("now", Timestamp.from(now))
        .param("tenant", tenantId)
        .param("id", id)
        .update();
  }

  @Override
  public void delete(UUID tenantId, UUID id) {
    jdbc.sql("delete from books where tenant_id = ? and id = ?").param(tenantId).param(id).update();
  }

  /** Adds formats and contributors: two queries however many books there are. */
  private List<SavedBook> complete(List<Row> rows) {
    if (rows.isEmpty()) {
      return List.of();
    }
    List<UUID> ids = rows.stream().map(Row::id).toList();
    Map<UUID, List<BookFormat>> formats = new HashMap<>();
    jdbc.sql("select * from book_formats where book_id in (:ids) order by book_id, position")
        .param("ids", ids)
        .query(row -> {
          String isbn = row.getString("isbn");
          formats
              .computeIfAbsent(row.getObject("book_id", UUID.class), k -> new ArrayList<>())
              .add(
                  new BookFormat(
                      row.getObject("id", UUID.class),
                      FormatType.of(row.getString("format")),
                      isbn == null ? null : new Isbn(isbn)));
        });
    Map<UUID, List<Contributor>> people = new HashMap<>();
    jdbc.sql("select * from book_contributors where book_id in (:ids) order by book_id, position")
        .param("ids", ids)
        .query(row -> {
          people
              .computeIfAbsent(row.getObject("book_id", UUID.class), k -> new ArrayList<>())
              .add(
                  new Contributor(
                      row.getString("name"), Contributor.Role.of(row.getString("role"))));
        });
    return rows.stream().map(r -> r.book(formats.get(r.id()), people.get(r.id()))).toList();
  }

  /** A book without its formats and contributors. */
  private record Row(
      UUID id,
      UUID tenantId,
      String title,
      String subtitle,
      String language,
      String description,
      Integer age,
      List<String> subjects,
      Rights rights,
      Accessibility accessibility,
      BookStatus status,
      Instant publishedAt,
      int version) {

    static Row read(ResultSet row, int n) throws SQLException {
      Timestamp published = row.getTimestamp("published_at");
      return new Row(
          row.getObject("id", UUID.class),
          row.getObject("tenant_id", UUID.class),
          row.getString("title"),
          row.getString("subtitle"),
          row.getString("language"),
          row.getString("description"),
          row.getObject("age_rating", Integer.class),
          List.of((String[]) row.getArray("subjects").getArray()),
          new Rights(
              row.getBoolean("public_domain"),
              List.of((String[]) row.getArray("territories").getArray())),
          JSON.readValue(row.getString("accessibility"), Accessibility.class),
          BookStatus.of(row.getString("status")),
          published == null ? null : published.toInstant(),
          row.getInt("version"));
    }

    SavedBook book(List<BookFormat> formats, List<Contributor> people) {
      return new SavedBook(
          id,
          tenantId,
          new BookDetails(
              title,
              subtitle,
              language,
              description,
              age,
              subjects,
              people,
              formats,
              rights,
              accessibility),
          status,
          publishedAt,
          version);
    }
  }
}
