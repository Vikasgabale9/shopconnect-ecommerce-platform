
package com.commerceflow.order.messaging;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class KafkaTransportIntegrationTest {

    private static final String TOPIC = "phase13.transport.test";

    @Container
    static final KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("apache/kafka-native:3.8.0")
    );

    @Test
    void publishesAndConsumesMessageThroughRealKafkaBroker() {
        Properties consumerProperties = new Properties();
        consumerProperties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers()
        );
        consumerProperties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "phase13-" + UUID.randomUUID()
        );
        consumerProperties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );
        consumerProperties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName()
        );
        consumerProperties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName()
        );

        try (KafkaConsumer<String, String> consumer =
                     new KafkaConsumer<>(consumerProperties)) {

            consumer.subscribe(List.of(TOPIC));

            Properties producerProperties = new Properties();
            producerProperties.put(
                    ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                    kafka.getBootstrapServers()
            );
            producerProperties.put(
                    ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                    StringSerializer.class.getName()
            );
            producerProperties.put(
                    ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                    StringSerializer.class.getName()
            );

            String eventId = UUID.randomUUID().toString();

            try (KafkaProducer<String, String> producer =
                         new KafkaProducer<>(producerProperties)) {

                producer.send(
                        new ProducerRecord<>(
                                TOPIC,
                                eventId,
                                "{\"eventType\":\"OrderCreated\"}"
                        )
                ).get();
            }

            long deadline = System.nanoTime()
                    + Duration.ofSeconds(15).toNanos();

            boolean received = false;

            while (System.nanoTime() < deadline && !received) {
                var records = consumer.poll(Duration.ofMillis(250));

                for (ConsumerRecord<String, String> record
                        : records.records(TOPIC)) {

                    if (eventId.equals(record.key())
                            && record.value().contains("OrderCreated")) {
                        received = true;
                        break;
                    }
                }
            }

            assertTrue(
                    received,
                    "Kafka consumer did not receive the published event"
            );

        } catch (Exception ex) {
            throw new AssertionError(
                    "Kafka transport integration test failed",
                    ex
            );
        }
    }
}
