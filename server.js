const express = require("express");
const cors = require("cors");

const { initializeApp, cert } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");

const serviceAccount = require("./firebase-service-account.json");

initializeApp({
    credential: cert(serviceAccount)
});

const app = express();

app.use(cors());
app.use(express.json());

app.get("/", (req, res) => {
    res.send("Helegram Notification Server Running 🚀");
});

app.post("/sendNotification", async (req, res) => {

    const { token, title, body } = req.body;

    try {

        const message = {
            notification: {
                title: title,
                body: body
            },
            token: token
        };

        const response = await getMessaging().send(message);

        res.json({
            success: true,
            response: response
        });

    } catch (error) {

        console.log(error);

        res.status(500).json({
            success: false,
            error: error.message
        });

    }

});

const PORT = 3000;

app.listen(PORT, () => {
    console.log(`Server started on port ${PORT}`);
});