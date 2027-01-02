package org.bibliotheca.platform.testing;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.testcontainers.kafka.KafkaContainer;

/** A real Kafka: sending as another service, and seeing what this one sent. */
public final class Topics {

  private static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  private static final KafkaProducer<String, byte[]> PRODUCER;

  static {
    KAFKA.start();
    Properties p = new Properties();
    p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
    p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
    PRODUCER = new KafkaProducer<>(p);
  }

  /** Reads a message, as a generated class's {@code parseFrom} does. */
  @FunctionalInterface
  public interface Parser<T> {
    T parse(byte[] message) throws Exception;
  }

  private Topics() {}

  public static String servers() {
    return KAFKA.getBootstrapServers();
  }

  public static void publish(String topic, Object key, byte[] message) {
    try {
      PRODUCER.send(new ProducerRecord<>(topic, String.valueOf(key), message)).get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** Whether an event on the topic matches, within 20 seconds. */
  public static <T> boolean seen(String topic, Parser<T> parser, Predicate<T> wanted) {
    return seen(topic, parser, wanted, Duration.ofSeconds(20));
  }

  /** Whether none does. Waits 3 seconds, so call it after something else has arrived. */
  public static <T> boolean unseen(String topic, Parser<T> parser, Predicate<T> wanted) {
    return !seen(topic, parser, wanted, Duration.ofSeconds(3));
  }

  private static <T> boolean seen(
      String topic, Parser<T> parser, Predicate<T> wanted, Duration within) {
    Properties p = new Properties();
    p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID());
    p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
    try (KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(p)) {
      consumer.subscribe(List.of(topic));
      long until = System.nanoTime() + within.toNanos();
      while (System.nanoTime() < until) {
        for (var record : consumer.poll(Duration.ofMillis(300))) {
          if (wanted.test(parser.parse(record.value()))) {
            return true;
          }
        }
      }
      return false;
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
