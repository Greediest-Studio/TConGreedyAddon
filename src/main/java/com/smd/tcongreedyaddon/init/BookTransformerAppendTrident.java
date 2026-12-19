package com.smd.tcongreedyaddon.init;

import com.smd.tcongreedyaddon.Tags;
import com.smd.tcongreedyaddon.tools.trident.TinkerTrident;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.PageData;
import slimeknights.mantle.client.book.data.SectionData;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.tconstruct.library.book.content.ContentListing;
import slimeknights.tconstruct.library.book.content.ContentTool;
import slimeknights.tconstruct.library.book.sectiontransformer.SectionTransformer;

public class BookTransformerAppendTrident extends SectionTransformer {
    public BookTransformerAppendTrident() {
        super("tools");
    }

    @Override
    public void transform(BookData book, SectionData section) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(Tags.MOD_ID, "trident"));
        if (!(item instanceof TinkerTrident) || section.pages.isEmpty()
                || !(section.pages.get(0).content instanceof ContentListing)) {
            return;
        }

        TinkerTrident trident = (TinkerTrident) item;
        ContentTool content = new ContentTool(trident);
        content.text = new TextData[] {new TextData(I18n.format("book.tcongreedyaddon.trident.description"))};
        content.properties = new String[] {
                I18n.format("book.tcongreedyaddon.trident.forge"),
                I18n.format("book.tcongreedyaddon.trident.damage"),
                I18n.format("book.tcongreedyaddon.trident.upgrades")
        };
        PageData page = addPage(section, trident.getIdentifier(), ContentTool.ID, content);
        ((ContentListing) section.pages.get(0).content).addEntry(trident.getLocalizedName(), page);
    }
}
