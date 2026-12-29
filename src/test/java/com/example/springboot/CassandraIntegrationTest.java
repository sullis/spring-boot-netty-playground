package com.example.springboot;

import java.util.List;
import java.util.UUID;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.Row;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.cassandra.core.CassandraTemplate;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;
import org.testcontainers.cassandra.CassandraContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
		webEnvironment = SpringBootTest.WebEnvironment.NONE,
		properties = "spring.cassandra.keyspace-name=playground")
@Testcontainers
class CassandraIntegrationTest {

	private static final String CASSANDRA_VERSION = "5.0.9";

	@Container
	@ServiceConnection
	static CassandraContainer cassandra = new CassandraContainer("cassandra:" + CASSANDRA_VERSION)
			.withInitScript("cassandra/init.cql");

	@Autowired
	private CqlSession session;

	@Autowired
	private CassandraTemplate cassandraTemplate;

	@BeforeEach
	void truncateGreetings() {
		cassandraTemplate.truncate(Greeting.class);
	}

	@Test
	void sessionIsConnectedToPlaygroundKeyspace() {
		assertThat(session.getKeyspace())
				.hasValueSatisfying(keyspace -> assertThat(keyspace.asInternal()).isEqualTo("playground"));
		String releaseVersion = session.execute("SELECT release_version FROM system.local")
				.one()
				.getString("release_version");
		assertThat(releaseVersion).isEqualTo(CASSANDRA_VERSION);
	}

	@Test
	void insertAndSelectGreeting() {
		Greeting greeting = new Greeting(newId(), "Hello Cassandra");

		cassandraTemplate.insert(greeting);

		assertThat(cassandraTemplate.selectOneById(greeting.id(), Greeting.class))
				.isNotNull()
				.isEqualTo(greeting);
		assertThat(cassandraTemplate.count(Greeting.class)).isEqualTo(1);
	}

	@Test
	void insertedGreetingIsStoredInGreetingsTable() {
		Greeting greeting = new Greeting(newId(), "Hello CQL");

		cassandraTemplate.insert(greeting);

		Row row = session.execute("SELECT id, message FROM greetings WHERE id = ?", greeting.id()).one();
		assertThat(row).isNotNull();
		assertThat(row.getUuid("id")).isEqualTo(greeting.id());
		assertThat(row.getUuid("id").version()).isEqualTo(7);
		assertThat(row.getString("message")).isEqualTo("Hello CQL");
	}

	@Test
	void insertWithExistingIdOverwritesRow() {
		UUID id = newId();

		cassandraTemplate.insert(new Greeting(id, "first"));
		cassandraTemplate.insert(new Greeting(id, "second"));

		assertThat(cassandraTemplate.count(Greeting.class)).isEqualTo(1);
		assertThat(cassandraTemplate.selectOneById(id, Greeting.class))
				.isEqualTo(new Greeting(id, "second"));
	}

	@Test
	void insertSeveralGreetingsAndCount() {
		List<Greeting> greetings = List.of(
				new Greeting(newId(), "Hello"),
				new Greeting(newId(), "Bonjour"),
				new Greeting(newId(), "Hola"),
				new Greeting(newId(), "Ciao"),
				new Greeting(newId(), "Hallo"));

		greetings.forEach(cassandraTemplate::insert);

		assertThat(cassandraTemplate.count(Greeting.class)).isEqualTo(greetings.size());
		assertThat(cassandraTemplate.select("SELECT * FROM greetings", Greeting.class))
				.containsExactlyInAnyOrderElementsOf(greetings);
	}

	private static UUID newId() {
		return UUID.ofEpochMillis(System.currentTimeMillis());
	}

	@Table("greetings")
	record Greeting(@PrimaryKey UUID id, String message) {
	}

}
