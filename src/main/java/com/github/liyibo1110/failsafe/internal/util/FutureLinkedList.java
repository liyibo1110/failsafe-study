package com.github.liyibo1110.failsafe.internal.util;

import org.w3c.dom.Node;

import java.util.concurrent.CompletableFuture;

/**
 * 是一个线程安全，能自动移除已完成Future的等待队列。
 * Future完成后将自动从队列中移除，同时支持头部弹出，主要用于：
 * 1、执行异步链
 * 2、调度控制
 * 不直接使用java.util.LinkedList，是因为remove的时间复杂度是O(n)，而本实现是O(1)
 * @author liyibo
 * @date 2026-02-15 19:17
 */
public class FutureLinkedList {
    Node head;
    Node tail;

    public synchronized CompletableFuture<Void> add() {
        Node node = new Node();
        node.future = new CompletableFuture<>();    // 只用来标记“完成了事件”，不是用来传递计算结果
        node.future.whenComplete((result, error) -> remove(node));  // 完成后移除自己，整个链表中最重要的设计点

        if(head == null)    // 空链表
            head = tail = node;
        else {
            tail.next = node;
            node.prev = tail;
            tail = node;
        }
        return node.future;
    }

    private synchronized void remove(Node node) {
        if(node.prev != null)
            node.prev.next = node.next;
        if(node.next != null)
            node.next.prev = node.prev;
        if(head == node)
            head = node.next;
        if(tail == node)
            tail = node.prev;
    }

    public synchronized CompletableFuture<Void> pollFirst() {
        Node prevHead = head;
        if(head != null) {
            head = head.next;
            if(head != null)
                head.prev = null;
        }
        return prevHead == null ? null : prevHead.future;
    }

    static class Node {
        Node prev;
        Node next;
        CompletableFuture<Void> future;
    }
}
