package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.RedisCompareAndDeleteResult;
import com.project.order_and_delivery_management.core.model.RedisGeoSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.*;

import com.project.order_and_delivery_management.core.model.RedisCompareAndSetResult;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private static final DefaultRedisScript<Long> COMPARE_AND_SET_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local current = redis.call('GET', KEYS[1])
    
                    if not current then
                        return 0
                    end
    
                    if current ~= ARGV[1] then
                        return -1
                    end
    
                    redis.call(
                        'SET',
                        KEYS[1],
                        ARGV[2],
                        'PX',
                        ARGV[3]
                    )
    
                    return 1
                    """,
                    Long.class
            );

    private static final DefaultRedisScript<Long>
            COMPARE_AND_DELETE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local current = redis.call(
                        'GET',
                        KEYS[1]
                    )
    
                    if not current then
                        return 0
                    end
    
                    if current ~= ARGV[1] then
                        return -1
                    end
    
                    redis.call(
                        'DEL',
                        KEYS[1]
                    )
    
                    return 1
                    """,
                    Long.class
            );

    private static final DefaultRedisScript<Long> ADD_TO_SET_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local added = redis.call(
                        'SADD',
                        KEYS[1],
                        ARGV[1]
                    )
    
                    redis.call(
                        'PEXPIRE',
                        KEYS[1],
                        ARGV[2]
                    )
    
                    return added
                    """,
                    Long.class
            );

    private static final DefaultRedisScript<Long> REMOVE_FROM_SET_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local removed = redis.call(
                        'SREM',
                        KEYS[1],
                        ARGV[1]
                    )
    
                    if redis.call('SCARD', KEYS[1]) == 0 then
                        redis.call('DEL', KEYS[1])
                    end
    
                    return removed
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public <T> void set(String key, T value, Duration ttl) {
        redisTemplate.opsForValue().set(key, serialize(value), ttl);
    }

    public <T> boolean setIfAbsent(String key, T value, Duration ttl) {
        Boolean saved = redisTemplate.opsForValue()
                .setIfAbsent(key, serialize(value), ttl);

        return Boolean.TRUE.equals(saved);
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        String jsonValue = redisTemplate.opsForValue().get(key);

        if (jsonValue == null) {
            return Optional.empty();
        }

        return Optional.of(
                deserialize(key, jsonValue, type)
        );
    }

    public <T> Map<String, T> getAll(
            Collection<String> keys,
            Class<T> type
    ) {
        validateRedisKeys(keys);

        if (type == null) {
            throw new IllegalArgumentException(
                    "Redis target type must not be null"
            );
        }

        if (keys.isEmpty()) {
            return Map.of();
        }

        List<String> orderedKeys = List.copyOf(keys);

        List<String> jsonValues =
                redisTemplate.opsForValue().multiGet(orderedKeys);

        if (jsonValues == null
                || jsonValues.size() != orderedKeys.size()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        Map<String, T> values = new LinkedHashMap<>();

        for (int index = 0; index < orderedKeys.size(); index++) {
            String jsonValue = jsonValues.get(index);

            if (jsonValue == null) {
                continue;
            }

            String key = orderedKeys.get(index);

            values.put(
                    key,
                    deserialize(key, jsonValue, type)
            );
        }

        return Map.copyOf(values);
    }

    public <T> RedisCompareAndSetResult compareAndSet(
            String key,
            T expectedValue,
            T newValue,
            Duration ttl
    ) {
        validateTtl(ttl);

        Long result = redisTemplate.execute(
                COMPARE_AND_SET_SCRIPT,
                List.of(key),
                serialize(expectedValue),
                serialize(newValue),
                String.valueOf(ttl.toMillis())
        );

        if (result == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        return switch (result.intValue()) {
            case 1 -> RedisCompareAndSetResult.UPDATED;
            case 0 -> RedisCompareAndSetResult.NOT_FOUND;
            case -1 -> RedisCompareAndSetResult.MISMATCH;
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        };
    }

    public <T> RedisCompareAndDeleteResult compareAndDelete(
            String key,
            T expectedValue
    ) {
        Long result = redisTemplate.execute(
                COMPARE_AND_DELETE_SCRIPT,
                List.of(key),
                serialize(expectedValue)
        );

        if (result == null) {
            throw new BusinessException(
                    ErrorCode.SYSTEM_ERROR
            );
        }

        return switch (result.intValue()) {
            case 1 ->
                    RedisCompareAndDeleteResult.DELETED;

            case 0 ->
                    RedisCompareAndDeleteResult.NOT_FOUND;

            case -1 ->
                    RedisCompareAndDeleteResult.MISMATCH;

            default ->
                    throw new BusinessException(
                            ErrorCode.SYSTEM_ERROR
                    );
        };
    }

    public boolean addToSet(
            String key,
            String value,
            Duration ttl
    ) {
        validateTtl(ttl);

        Long result = redisTemplate.execute(
                ADD_TO_SET_SCRIPT,
                List.of(key),
                value,
                String.valueOf(ttl.toMillis())
        );

        if (result == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        return result == 1L;
    }

    public Set<String> getSetMembers(String key) {
        Set<String> members = redisTemplate.opsForSet().members(key);

        if (members == null) {
            return Collections.emptySet();
        }

        return Set.copyOf(members);
    }

    public boolean removeFromSet(
            String key,
            String value
    ) {
        Long result = redisTemplate.execute(
                REMOVE_FROM_SET_SCRIPT,
                List.of(key),
                value
        );

        if (result == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        return result == 1L;
    }

    public long deleteAll(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return 0;
        }

        Long deleted = redisTemplate.delete(keys);

        return deleted == null ? 0 : deleted;
    }

    private void validateTtl(Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException(
                    "Redis TTL must be greater than zero"
            );
        }
    }

    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            log.error(
                    "Failed to serialize Redis value. valueType={}",
                    value == null ? null : value.getClass().getName(),
                    exception
            );
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
    }

    public void addGeoLocation(
            String key,
            String member,
            double longitude,
            double latitude
    ) {
        validateGeoKey(key);
        validateGeoMember(member);
        validateCoordinates(longitude, latitude);

        Long result = redisTemplate.opsForGeo().add(
                key,
                new Point(longitude, latitude),
                member
        );

        if (result == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
    }

    public List<RedisGeoSearchResult> searchGeoLocations(
            String key,
            double longitude,
            double latitude,
            double radiusMeters,
            int limit
    ) {
        validateGeoKey(key);
        validateCoordinates(longitude, latitude);

        if (!Double.isFinite(radiusMeters) || radiusMeters <= 0) {
            throw new IllegalArgumentException(
                    "Redis GEO search radius must be greater than zero"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Redis GEO search limit must be greater than zero"
            );
        }

        RedisGeoCommands.GeoSearchCommandArgs args =
                RedisGeoCommands.GeoSearchCommandArgs
                        .newGeoSearchArgs()
                        .includeDistance()
                        .sortAscending()
                        .limit(limit);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().search(
                        key,
                        GeoReference.fromCoordinate(longitude, latitude),
                        new Distance(
                                radiusMeters,
                                RedisGeoCommands.DistanceUnit.METERS
                        ),
                        args
                );

        if (results == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        List<RedisGeoSearchResult> searchResults =
                new ArrayList<>(results.getContent().size());

        results.getContent().forEach(result -> {
            Distance distance = result.getDistance();

            if (distance == null) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR);
            }

            searchResults.add(
                    new RedisGeoSearchResult(
                            result.getContent().getName(),
                            distance.getValue()
                    )
            );
        });

        return List.copyOf(searchResults);
    }

    public boolean removeGeoLocation(
            String key,
            String member
    ) {
        return removeGeoLocations(
                key,
                List.of(member)
        ) > 0;
    }

    public long removeGeoLocations(
            String key,
            Collection<String> members
    ) {
        validateGeoKey(key);

        if (members == null) {
            throw new IllegalArgumentException(
                    "Redis GEO members must not be null"
            );
        }

        if (members.isEmpty()) {
            return 0;
        }

        members.forEach(this::validateGeoMember);

        Long removed = redisTemplate.opsForGeo().remove(
                key,
                members.toArray(String[]::new)
        );

        if (removed == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        return removed;
    }

    private void validateGeoKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException(
                    "Redis GEO key must not be blank"
            );
        }
    }

    private void validateGeoMember(String member) {
        if (member == null || member.isBlank()) {
            throw new IllegalArgumentException(
                    "Redis GEO member must not be blank"
            );
        }
    }

    private void validateCoordinates(
            double longitude,
            double latitude
    ) {
        if (!Double.isFinite(longitude)
                || longitude < -180
                || longitude > 180) {
            throw new IllegalArgumentException(
                    "Longitude must be between -180 and 180"
            );
        }

        if (!Double.isFinite(latitude)
                || latitude < -90
                || latitude > 90) {
            throw new IllegalArgumentException(
                    "Latitude must be between -90 and 90"
            );
        }
    }

    private void validateRedisKeys(Collection<String> keys) {
        if (keys == null) {
            throw new IllegalArgumentException(
                    "Redis keys must not be null"
            );
        }

        if (keys.stream().anyMatch(
                key -> key == null || key.isBlank()
        )) {
            throw new IllegalArgumentException(
                    "Redis keys must not contain blank values"
            );
        }
    }

    private <T> T deserialize(
            String key,
            String jsonValue,
            Class<T> type
    ) {
        try {
            return objectMapper.readValue(jsonValue, type);
        } catch (JacksonException exception) {
            log.error(
                    "Failed to deserialize Redis value. key={}, targetType={}",
                    key,
                    type.getName(),
                    exception
            );
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
    }

}