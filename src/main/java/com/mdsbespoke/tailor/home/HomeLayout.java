package com.mdsbespoke.tailor.home;

/** How a section of the home page is laid out. */
public enum HomeLayout {
    /** The opening picture: the first thing a customer sees, the full width and height of the screen. */
    HERO,
    /** A wide picture with its words over it. */
    FULL,
    /** A picture on one side and its words on the other. */
    SPLIT,
    /** A card half the page wide; two tiles in a row sit side by side. */
    TILE,
    /** One picture of the sliding banner at the top; neighbouring slides slide past one after another. */
    SLIDE
}
