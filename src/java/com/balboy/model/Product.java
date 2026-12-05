package com.balboy.model;

import com.balboy.util.Util;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Product {
    public int id;
    public String sku, name, description, department, category, sizes = "", colors = "", material, audience;
    public double price;
    public boolean isNew;
    public Timestamp createdAt;
    public int mainImage;                            // IMAGE_ID of the main picture (0 = none)
    public List<Integer> images = new ArrayList<>(); // all IMAGE_IDs, main first (filled by get())
    public List<Integer> slots = new ArrayList<>();  // SORT_NO for each entry of images

    public List<String> sizeList()  { return Util.csv(sizes); }
    public List<String> colorList() { return Util.csv(colors); }
}
