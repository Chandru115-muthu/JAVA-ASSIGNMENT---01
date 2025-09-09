package com.scheduler;

import java.time.*;
import java.util.*;

class User {
    private int id;
    private String name;
    private String email;
    private String role;

    public User(int id, String name, String email, String role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }

    public void setRole(String role) { this.role = role; }

    @Override
    public String toString() {
        return "User{" + id + ", " + name + ", " + email + ", " + role + "}";
    }
}

// Abstract Channel Class
abstract class Channel {
    protected int channelId;
    protected String name;
    protected int rateLimit;
    protected int usedToday;
    protected boolean status; // Active/inactive

    public Channel(int channelId, String name, int rateLimit) {
        this.channelId = channelId;
        this.name = name;
        this.rateLimit = rateLimit;
        this.status = true;
        this.usedToday = 0;
    }

    public int getChannelId() { return channelId; }
    public String getName() { return name; }
    public boolean isActive() { return status; }
    public int getRemainingQuota() { return rateLimit - usedToday; }

    public void deactivate() { this.status = false; }

    public abstract boolean validate(Post post);
    public abstract boolean publish(Post post);

    public void incrementUsage() {
        usedToday++;
    }

    public void resetDailyQuota() {
        usedToday = 0;
    }

    @Override
    public String toString() {
        return name + " (Used: " + usedToday + "/" + rateLimit + ")";
    }
}

// TwitterChannel Class
class TwitterChannel extends Channel {
    public TwitterChannel(int channelId) {
        super(channelId, "Twitter", 5);
    }

    @Override
    public boolean validate(Post post) {
        return post.getContent().length() <= 280;
    }

    @Override
    public boolean publish(Post post) {
        if (!status || usedToday >= rateLimit) return false;
        incrementUsage();
        post.setStatus("PUBLISHED");
        return true;
    }
}

class LinkedInChannel extends Channel {
    public LinkedInChannel(int channelId) {
        super(channelId, "LinkedIn", 10);
    }

    @Override
    public boolean validate(Post post) {
        return post.getContent().length() <= 1300;
    }

    @Override
    public boolean publish(Post post) {
        if (!status || usedToday >= rateLimit) return false;
        incrementUsage();
        post.setStatus("PUBLISHED");
        return true;
    }
}

// Post Class
class Post {
    private static int counter = 100;

    private int postId;
    private String content;
    private LocalDateTime scheduledTime;
    private Channel channel;
    private String status;

    public Post(String content, LocalDateTime scheduledTime, Channel channel) {
        this.postId = counter++;
        this.content = content;
        this.scheduledTime = scheduledTime;
        this.channel = channel;
        this.status = "CREATED";
    }

    public int getPostId() { return postId; }
    public String getContent() { return content; }
    public LocalDateTime getScheduledTime() { return scheduledTime; }
    public Channel getChannel() { return channel; }
    public String getStatus() { return status; }

    public void setStatus(String status) {
        // Encapsulated allowed transitions
        if (status.equals("SCHEDULED") || status.equals("PUBLISHED") || status.equals("FAILED"))
            this.status = status;
    }

    @Override
    public String toString() {
        return "Post#" + postId + " [" + channel.getName() + "] (" + status + ") - " + content;
    }
}

// SchedulerService Class
class SchedulerService {
    private List<User> users = new ArrayList<>();
    private List<Channel> channels = new ArrayList<>();
    private List<Post> posts = new ArrayList<>();

    public void addUser(User user) {
        users.add(user);
        System.out.println("Added User: " + user);
    }

    public void addChannel(Channel channel) {
        channels.add(channel);
        System.out.println("Added Channel: " + channel.getName());
    }

    public Post createPost(String content, LocalDateTime time, Channel channel) {
        Post post = new Post(content, time, channel);
        posts.add(post);
        return post;
    }

    public void schedule(Post post) {
        post.setStatus("SCHEDULED");
    }

    public void schedule(Post post, LocalDateTime time) {
        post.setStatus("SCHEDULED");
    }

    public void publishScheduledPosts() {
        for (Post post : posts) {
            if (post.getStatus().equals("SCHEDULED") &&
                post.getScheduledTime().isBefore(LocalDateTime.now())) {
                boolean valid = post.getChannel().validate(post);
                boolean published = valid && post.getChannel().publish(post);
                if (!published) {
                    post.setStatus("FAILED");
                }
            }
        }
    }

    public void listByChannel(String channelName) {
        System.out.println("Posts for channel: " + channelName);
        for (Post p : posts) {
            if (p.getChannel().getName().equalsIgnoreCase(channelName)) {
                System.out.println(p);
            }
        }
    }

    public void reportStatus() {
        int published = 0, failed = 0;
        for (Post p : posts) {
            if (p.getStatus().equals("PUBLISHED")) published++;
            else if (p.getStatus().equals("FAILED")) failed++;
        }
        int total = published + failed;
        double rate = total == 0 ? 0 : (published * 100.0 / total);
        System.out.println("Total Posts: " + total + ", Published: " + published +
                ", Failed: " + failed + ", Success Rate: " + String.format("%.2f", rate) + "%");
    }

    public List<Channel> getChannels() {
        return channels;
    }
}

// Main Class
public class SchedulerAppMain {
    public static void main(String[] args) {
        SchedulerService service = new SchedulerService();

        // Users
        User u1 = new User(1, "Alice", "alice@example.com", "admin");
        User u2 = new User(2, "Bob", "bob@example.com", "editor");

        service.addUser(u1);
        service.addUser(u2);

        // Channels
        Channel twitter = new TwitterChannel(101);
        Channel linkedin = new LinkedInChannel(102);

        service.addChannel(twitter);
        service.addChannel(linkedin);

        Post p1 = service.createPost("Hello Twitter World!", LocalDateTime.now().minusMinutes(5), twitter);
        Post p2 = service.createPost("Professional update for LinkedIn!", LocalDateTime.now().minusMinutes(1), linkedin);
        Post p3 = service.createPost("This will fail because it's too long for Twitter: " + "X".repeat(300),
                LocalDateTime.now().minusMinutes(2), twitter);

        service.schedule(p1);
        service.schedule(p2);
        service.schedule(p3);

        service.publishScheduledPosts();

        System.out.println("\n--- Twitter Posts ---");
        service.listByChannel("Twitter");

        System.out.println("\n--- LinkedIn Posts ---");
        service.listByChannel("LinkedIn");

        System.out.println("\n--- Publish Report ---");
        service.reportStatus();
    }
}
