package kh.evion.common.util;

import org.springframework.stereotype.Component;

import com.cloudinary.Cloudinary;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProfileImageUtil {

    private final Cloudinary cloudinary;

    public String getProfileUrl(String profile) {

        if(profile == null || !profile.startsWith("evion/profile/")){
            return null;
        }

        return cloudinary.url().secure(true).generate(profile);
    }
}