package com.example.court;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import static org.junit.jupiter.api.Assertions.*;

class FlywayMigrationTest {
 private Flyway flyway(String url,boolean baseline){return Flyway.configure().dataSource(url,"sa","")
  .locations("classpath:db/migration").schemas("COURT_SCHEMA").defaultSchema("COURT_SCHEMA")
  .baselineOnMigrate(baseline).baselineVersion("0").cleanDisabled(true).load();}
 @Test void newDatabaseMigratesAndSecondRunIsNoOp(){
  var f=flyway("jdbc:h2:mem:fresh_migrations;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",false);
  assertEquals(2,f.migrate().migrationsExecuted);assertEquals("2",f.info().current().getVersion().getVersion());
  assertEquals(0,f.migrate().migrationsExecuted);f.validate();
 }
 @Test void existingSchemaPreservesDataAndRequiresExplicitBaseline() throws Exception {
  String url="jdbc:h2:mem:legacy_migrations;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
  try(var c=DriverManager.getConnection(url,"sa","");var st=c.createStatement()){
   st.execute("CREATE SCHEMA COURT_SCHEMA");st.execute("SET SCHEMA COURT_SCHEMA");
   String sql=new String(getClass().getResourceAsStream("/db/migration/V1__initial_court_schema.sql").readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
   for(String part:sql.split(";"))if(!part.isBlank())st.execute(part);
   st.execute("INSERT INTO users(email,password) VALUES ('preserve@example.com','hashed-password')");
  }
  assertThrows(org.flywaydb.core.api.FlywayException.class,()->flyway(url,false).migrate());
  var f=flyway(url,true);assertEquals(2,f.migrate().migrationsExecuted);
  try(var c=DriverManager.getConnection(url,"sa","");var st=c.createStatement();var rs=st.executeQuery("SELECT email FROM COURT_SCHEMA.users")){
   assertTrue(rs.next());assertEquals("preserve@example.com",rs.getString(1));assertFalse(rs.next());
  }
  assertEquals(0,f.migrate().migrationsExecuted);
 }
}
