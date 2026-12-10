"use client";

import React, { createContext, useContext, useState, useSyncExternalStore } from "react";
import type { CartItem } from "@/lib/types/publishing";

interface CartContextValue {
  items: CartItem[];
  wishlistIds: string[];
  isDrawerOpen: boolean;
  setDrawerOpen: (open: boolean) => void;
  addItem: (item: CartItem) => void;
  removeItem: (bookId: string) => void;
  clearCart: () => void;
  toggleWishlist: (bookId: string) => void;
  isInCart: (bookId: string) => boolean;
  isWishlisted: (bookId: string) => boolean;
  subtotalMinor: number;
  discountMinor: number;
  totalMinor: number;
}

const CartContext = createContext<CartContextValue | undefined>(undefined);

const CART_KEY = "kqm-cart-v1";
const WISHLIST_KEY = "kqm-wishlist-v1";
const STORE_EVENT = "kqm-cart-change";

const EMPTY_CART: CartItem[] = [];
const EMPTY_WISHLIST: string[] = [];

let cachedCartRaw: string | null = null;
let cachedCartVal: CartItem[] = EMPTY_CART;
let cachedWishRaw: string | null = null;
let cachedWishVal: string[] = EMPTY_WISHLIST;

function subscribeStore(callback: () => void) {
  window.addEventListener("storage", callback);
  window.addEventListener(STORE_EVENT, callback);
  return () => {
    window.removeEventListener("storage", callback);
    window.removeEventListener(STORE_EVENT, callback);
  };
}

function getCartSnapshot(): CartItem[] {
  try {
    const raw = window.localStorage.getItem(CART_KEY);
    if (raw !== cachedCartRaw) {
      cachedCartRaw = raw;
      cachedCartVal = raw ? (JSON.parse(raw) as CartItem[]) : EMPTY_CART;
    }
    return cachedCartVal;
  } catch {
    return EMPTY_CART;
  }
}

function getWishlistSnapshot(): string[] {
  try {
    const raw = window.localStorage.getItem(WISHLIST_KEY);
    if (raw !== cachedWishRaw) {
      cachedWishRaw = raw;
      cachedWishVal = raw ? (JSON.parse(raw) as string[]) : EMPTY_WISHLIST;
    }
    return cachedWishVal;
  } catch {
    return EMPTY_WISHLIST;
  }
}

export function CartProvider({ children }: { children: React.ReactNode }) {
  const items = useSyncExternalStore(subscribeStore, getCartSnapshot, () => EMPTY_CART);
  const wishlistIds = useSyncExternalStore(
    subscribeStore,
    getWishlistSnapshot,
    () => EMPTY_WISHLIST
  );
  const [isDrawerOpen, setDrawerOpen] = useState(false);

  const persistCart = (next: CartItem[]) => {
    const raw = JSON.stringify(next);
    cachedCartRaw = raw;
    cachedCartVal = next;
    window.localStorage.setItem(CART_KEY, raw);
    window.dispatchEvent(new Event(STORE_EVENT));
  };

  const addItem = (item: CartItem) => {
    if (items.some((existing) => existing.bookId === item.bookId)) {
      setDrawerOpen(true);
      return;
    }
    persistCart([...items, item]);
    setDrawerOpen(true);
  };

  const removeItem = (bookId: string) => {
    persistCart(items.filter((i) => i.bookId !== bookId));
  };

  const clearCart = () => {
    persistCart([]);
  };

  const toggleWishlist = (bookId: string) => {
    const exists = wishlistIds.includes(bookId);
    const next = exists
      ? wishlistIds.filter((id) => id !== bookId)
      : [...wishlistIds, bookId];
    const raw = JSON.stringify(next);
    cachedWishRaw = raw;
    cachedWishVal = next;
    window.localStorage.setItem(WISHLIST_KEY, raw);
    window.dispatchEvent(new Event(STORE_EVENT));
  };

  const isInCart = (bookId: string) => items.some((i) => i.bookId === bookId);
  const isWishlisted = (bookId: string) => wishlistIds.includes(bookId);

  const subtotalMinor = items.reduce((sum, i) => sum + i.priceMinor, 0);
  const totalMinor = items.reduce(
    (sum, i) => sum + (i.discountPriceMinor ?? i.priceMinor),
    0
  );
  const discountMinor = Math.max(0, subtotalMinor - totalMinor);

  return (
    <CartContext.Provider
      value={{
        items,
        wishlistIds,
        isDrawerOpen,
        setDrawerOpen,
        addItem,
        removeItem,
        clearCart,
        toggleWishlist,
        isInCart,
        isWishlisted,
        subtotalMinor,
        discountMinor,
        totalMinor,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error("useCart must be used inside CartProvider");
  return ctx;
}
