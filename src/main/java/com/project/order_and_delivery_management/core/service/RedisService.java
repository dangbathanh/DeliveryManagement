package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.RedisCompareAndDeleteResult;
import com.project.order_and_delivery_management.core.model.RedisGeoSearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;

import java.time.Duration;
import java.util.*;

import com.project.order_and_delivery_management.core.model.RedisCompareAndSetResult;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Service
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate redisTemplate;
    private final RedisJsonCodec redisJsonCodec;

    @Qualifier("compareAndSetRedisScript")
    private final DefaultRedisScript<Long> compareAndSetScript;

    @Qualifier("compareAndSetKeepTtlRedisScript")
    private final DefaultRedisScript<Long> compareAndSetKeepTtlScript;

    @Qualifier("compareAndDeleteRedisScript")
    private final DefaultRedisScript<Long> compareAndDeleteScript;

    public <T> void set(String key, T value, Duration ttl) {
        validateRedisKey(key);
        validateTtl(ttl);

        redisTemplate.opsForValue().set(
                key,
                redisJsonCodec.serialize(value),
                ttl
        );
    }

    public <T> boolean setIfAbsent(
            String key,
            T value,
            Duration ttl
    ) {
        validateRedisKey(key);
        validateTtl(ttl);

        Boolean saved = redisTemplate.opsForValue()
                .setIfAbsent(
                        key,
                        redisJsonCodec.serialize(value),
                        ttl
                );

        return Boolean.TRUE.equals(saved);
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        validateRedisKey(key);
        validateTargetType(type);

        String jsonValue =
                redisTemplate.opsForValue().get(key);

        if (jsonValue == null) {
            return Optional.empty();
        }

        return Optional.of(
                redisJsonCodec.deserialize(jsonValue, type)
        );
    }

    public <T> Map<String, T> getAll(
            Collection<String> keys,
            Class<T> type
    ) {
        validateRedisKeys(keys);
        validateTargetType(type);

        if (keys.isEmpty()) {
            return Map.of();
        }

        List<String> orderedKeys = List.copyOf(keys);

        List<String> jsonValues =
                redisTemplate.opsForValue()
                        .multiGet(orderedKeys);

        if (jsonValues == null
                || jsonValues.size() != orderedKeys.size()) {
            throw new IllegalStateException(
                    "Redis MGET returned an invalid result"
            );
        }

        Map<String, T> values = new LinkedHashMap<>();

        for (int index = 0;
             index < orderedKeys.size();
             index++) {
            String jsonValue = jsonValues.get(index);

            if (jsonValue == null) {
                continue;
            }

            values.put(
                    orderedKeys.get(index),
                    redisJsonCodec.deserialize(
                            jsonValue,
                            type
                    )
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
        validateRedisKey(key);
        validateTtl(ttl);

        Long result = redisTemplate.execute(
                compareAndSetScript,
                List.of(key),
                redisJsonCodec.serialize(expectedValue),
                redisJsonCodec.serialize(newValue),
                String.valueOf(ttl.toMillis())
        );

        return toCompareAndSetResult(
                result,
                "compareAndSet"
        );
    }

    public <T> RedisCompareAndSetResult compareAndSetKeepTtl(
            String key,
            T expectedValue,
            T newValue
    ) {
        validateRedisKey(key);

        Long result = redisTemplate.execute(
                compareAndSetKeepTtlScript,
                List.of(key),
                redisJsonCodec.serialize(expectedValue),
                redisJsonCodec.serialize(newValue)
        );

        return toCompareAndSetResult(
                result,
                "compareAndSetKeepTtl"
        );
    }

    public <T> RedisCompareAndDeleteResult compareAndDelete(
            String key,
            T expectedValue
    ) {
        validateRedisKey(key);

        Long result = redisTemplate.execute(
                compareAndDeleteScript,
                List.of(key),
                redisJsonCodec.serialize(expectedValue)
        );

        int resultCode = requireScriptResult(
                result,
                "compareAndDelete"
        );

        return switch (resultCode) {
            case 1 -> RedisCompareAndDeleteResult.DELETED;
            case 0 -> RedisCompareAndDeleteResult.NOT_FOUND;
            case -1 -> RedisCompareAndDeleteResult.MISMATCH;
            default -> throw unexpectedScriptResult(
                    "compareAndDelete",
                    resultCode
            );
        };
    }

    public boolean delete(String key) {
        validateRedisKey(key);

        return Boolean.TRUE.equals(
                redisTemplate.delete(key)
        );
    }

    public long deleteAll(Collection<String> keys) {
        validateRedisKeys(keys);

        if (keys.isEmpty()) {
            return 0;
        }

        Long deleted = redisTemplate.delete(keys);

        return deleted == null ? 0 : deleted;
    }

    public boolean exists(String key) {
        validateRedisKey(key);

        return Boolean.TRUE.equals(
                redisTemplate.hasKey(key)
        );
    }

    private RedisCompareAndSetResult toCompareAndSetResult(
            Long result,
            String operation
    ) {
        int resultCode =
                requireScriptResult(result, operation);

        return switch (resultCode) {
            case 1 -> RedisCompareAndSetResult.UPDATED;
            case 0 -> RedisCompareAndSetResult.NOT_FOUND;
            case -1 -> RedisCompareAndSetResult.MISMATCH;
            default -> throw unexpectedScriptResult(
                    operation,
                    resultCode
            );
        };
    }

    private int requireScriptResult(
            Long result,
            String operation
    ) {
        if (result == null) {
            throw new IllegalStateException(
                    "Redis script returned null operation="
                            + operation
            );
        }

        return result.intValue();
    }

    private IllegalStateException unexpectedScriptResult(
            String operation,
            int result
    ) {
        return new IllegalStateException(
                "Unexpected Redis script result operation="
                        + operation
                        + " result="
                        + result
        );
    }

    private void validateRedisKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException(
                    "Redis key must not be blank"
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

    private void validateTargetType(Class<?> type) {
        if (type == null) {
            throw new IllegalArgumentException(
                    "Redis target type must not be null"
            );
        }
    }

    private void validateTtl(Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException(
                    "Redis TTL must be greater than zero"
            );
        }
    }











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




}