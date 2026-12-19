package com.example.demo.execution;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaStreamsDefaultConfiguration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.KafkaStreamsConfiguration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
@EnableKafka
public class ExecutionConfig {

	@Value(value = "${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;
	
	@Value(value = "${spring.kafka.consumer.group-id}")
	private String consumerGroupId;
	
	@Bean
	public NewTopic jobExecutions() {
		return TopicBuilder.name("job-executions")
							.partitions(2)
							.replicas(1)
							.build();
	}
	
	
	@Bean
	public ProducerFactory<String, ExecutionMessage> jsonProducerFactory() {
		
		Map<String, Object> props = new HashMap<>();
		
		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);
		
		return new DefaultKafkaProducerFactory<>(props);
	}
	
	@Bean(name = "jsonKafkaTemplate")
	public KafkaTemplate<String, ExecutionMessage> jsonKafkaTemplate() {
		
		return new KafkaTemplate<>(jsonProducerFactory());
	}
	
	@Bean
	public ConsumerFactory<String, ExecutionMessage> consumerFactory() {
		
		Map<String, Object> config = new HashMap<>();
		
		config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		config.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroupId);
		config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		
		JacksonJsonDeserializer<ExecutionMessage> valueDeserializer = 
				new JacksonJsonDeserializer<>(ExecutionMessage.class);
		
		return new DefaultKafkaConsumerFactory<>(
								config,
								new StringDeserializer(),
								valueDeserializer);
	}
	
	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, ExecutionMessage> kafkaListenerContainerFactory() {
	
		ConcurrentKafkaListenerContainerFactory<String, ExecutionMessage> factory = 
				new ConcurrentKafkaListenerContainerFactory<>();
		
		factory.setConsumerFactory(consumerFactory());
		
		return factory;
	}
	
	@Bean
	public ProducerFactory<String, String> stringProducerFactory() {
		
		Map<String, Object> props = new HashMap<>();
		
		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		
		return new DefaultKafkaProducerFactory<>(props);
	}
	
	@Bean(name = "stringKafkaTemplate")
	public KafkaTemplate<String, String> stringKafkaTemplate() {
		
		return new KafkaTemplate<>(stringProducerFactory());
	}
}
