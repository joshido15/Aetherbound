        if (foregroundObjects != null) foregroundObjects.setVisible(true);
        if (interactableObjects != null) interactableObjects.setVisible(true);
        mapRenderer.render();
        if (backgroundObjects != null) backgroundObjects.setVisible(backgroundWasVisible);
        if (foregroundObjects != null) foregroundObjects.setVisible(foregroundWasVisible);
        if (interactableObjects != null) interactableObjects.setVisible(interactablesWereVisible);

        // Draw an enlarged, bobblehead-style face marker at the minimap center.
        // Keep the marker centered on the player's world position.
        final float minimapHeadSize = 46f;
        batch.setProjectionMatrix(minimapCamera.combined);
        batch.setColor(Color.WHITE);
        batch.begin();
        batch.draw(player.getMinimapFaceFrame(),
                player.getX() - minimapHeadSize * 0.5f,
                player.getY() - minimapHeadSize * 0.5f,
                minimapHeadSize,
                minimapHeadSize);
        batch.end();
        minimapFrameBuffer.end();
